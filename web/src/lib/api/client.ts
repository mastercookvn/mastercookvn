import { notifyApiError } from "@/lib/errorNotices";

import { problemFrom } from "./error";

/**
 * Browser-side client for the Spring API. Requests go straight to Spring as
 * non-credentialed CORS: Spring authenticates with a Bearer header, never cookies,
 * so no cookie or CSRF token is sent. The base URL comes from /api/config at runtime.
 * The access token lives only in memory; /api/auth/token mints it from the
 * httpOnly refresh cookie, so the refresh token never reaches browser JavaScript.
 */

export const API_PREFIX = "/api/v1";

export const HTTP_METHOD = {
  Get: "GET",
  Post: "POST",
  Put: "PUT",
  Delete: "DELETE",
} as const;

export type HttpMethod = (typeof HTTP_METHOD)[keyof typeof HTTP_METHOD];

type QueryScalar = string | number | boolean;

export type QueryParams = Record<
  string,
  QueryScalar | readonly QueryScalar[] | null | undefined
>;

export type ApiRequest = {
  method: HttpMethod;
  /** Path below /api/v1, e.g. "/dishes". */
  path: string;
  query?: QueryParams;
  /** JSON-serialised unless it is FormData. */
  body?: unknown;
  /** Create one per user action and reuse it when retrying that action. */
  idempotencyKey?: string;
  signal?: AbortSignal;
};

/** Answer of POST /api/auth/token. */
export type AccessTokenResponse = { accessToken: string; expiresIn: number };

type AccessToken = { value: string; expiresAt: number };

const CONFIG_ENDPOINT = "/api/config";

export const ACCESS_TOKEN_ENDPOINT = "/api/auth/token";

/** Spring revokes the whole token family when a refresh token is replayed, so tabs refresh one at a time. */
const REFRESH_LOCK = "mastercookvn:auth-refresh";

/** Refresh slightly early so a request never leaves with a token about to expire. */
const ACCESS_TOKEN_EXPIRY_MARGIN_MS = 30_000;

const AUTHORIZATION_HEADER = "Authorization";

const IDEMPOTENCY_HEADER = "Idempotency-Key";

export const newIdempotencyKey = () => crypto.randomUUID();

export function buildApiUrl(
  baseUrl: string,
  path: string,
  query: QueryParams = {}
): string {
  const url = new URL(`${baseUrl.replace(/\/+$/, "")}${API_PREFIX}${path}`);
  for (const [name, value] of Object.entries(query)) {
    if (value === null || value === undefined || value === "") continue;
    const values = Array.isArray(value) ? value : [value];
    for (const item of values) url.searchParams.append(name, String(item));
  }
  return url.toString();
}

let baseUrlRequest: Promise<string> | null = null;

function apiBaseUrl(): Promise<string> {
  baseUrlRequest ??= fetch(CONFIG_ENDPOINT, { cache: "no-store" })
    .then(async (response) => {
      if (!response.ok) throw await problemFrom(response);
      const config = (await response.json()) as { apiBaseUrl: string };
      return config.apiBaseUrl;
    })
    .catch((error: unknown) => {
      baseUrlRequest = null;
      throw error;
    });
  return baseUrlRequest;
}

let cachedAccessToken: AccessToken | null = null;

let accessTokenRequest: Promise<AccessToken | null> | null = null;

const withRefreshLock = <Result>(task: () => Promise<Result>) =>
  typeof navigator !== "undefined" && navigator.locks
    ? navigator.locks.request(REFRESH_LOCK, task)
    : task();

/** Null means nobody is signed in; it is not cached so a later sign-in is picked up. */
function refreshAccessToken(): Promise<AccessToken | null> {
  accessTokenRequest ??= withRefreshLock(async () => {
    const response = await fetch(ACCESS_TOKEN_ENDPOINT, {
      method: HTTP_METHOD.Post,
      cache: "no-store",
    });
    if (response.status === 401) return null;
    if (!response.ok) throw await problemFrom(response);
    const body = (await response.json()) as AccessTokenResponse;
    return {
      value: body.accessToken,
      expiresAt: Date.now() + body.expiresIn * 1000,
    };
  })
    .then((token) => {
      cachedAccessToken = token;
      return token;
    })
    .finally(() => {
      accessTokenRequest = null;
    });
  return accessTokenRequest;
}

async function accessToken(): Promise<string | null> {
  if (
    cachedAccessToken &&
    cachedAccessToken.expiresAt - ACCESS_TOKEN_EXPIRY_MARGIN_MS > Date.now()
  ) {
    return cachedAccessToken.value;
  }
  return (await refreshAccessToken())?.value ?? null;
}

/** Call after signing in or out so the next request does not reuse another account's token. */
export function forgetAccessToken() {
  cachedAccessToken = null;
}

/** Shared by the browser client and server-side calls (lib/api/server.ts). */
export async function sendApiRequest(
  baseUrl: string,
  request: ApiRequest,
  bearerToken: string | null = null
): Promise<Response> {
  const headers = new Headers({ Accept: "application/json" });
  if (bearerToken) {
    headers.set(AUTHORIZATION_HEADER, `Bearer ${bearerToken}`);
  }
  const isFormData = request.body instanceof FormData;
  if (request.body !== undefined && !isFormData) {
    headers.set("Content-Type", "application/json");
  }
  if (request.idempotencyKey) {
    headers.set(IDEMPOTENCY_HEADER, request.idempotencyKey);
  }

  return fetch(buildApiUrl(baseUrl, request.path, request.query), {
    method: request.method,
    headers,
    body:
      request.body === undefined
        ? undefined
        : isFormData
          ? (request.body as FormData)
          : JSON.stringify(request.body),
    mode: "cors",
    credentials: "omit",
    cache: "no-store",
    signal: request.signal,
  });
}

/** Parsed body of a Spring answer; throws ApiError on any non-2xx answer. */
export async function readApiResponse<Result>(
  response: Response
): Promise<Result> {
  if (!response.ok) throw await problemFrom(response);
  if (response.status === 204) return undefined as Result;
  return (await response.json()) as Result;
}

async function sendAsAccount<Result>(request: ApiRequest): Promise<Result> {
  const baseUrl = await apiBaseUrl();
  const token = await accessToken();
  let response = await sendApiRequest(baseUrl, request, token);

  // The access token can be revoked or expire early (sign-out elsewhere, role change).
  // A 401 means Spring did not run the command, so one retry with a fresh token is safe.
  if (response.status === 401 && token) {
    forgetAccessToken();
    response = await sendApiRequest(baseUrl, request, await accessToken());
  }

  return readApiResponse<Result>(response);
}

/** Calls Spring as the signed-in account, or anonymously when nobody is signed in. */
export async function apiRequest<Result>(request: ApiRequest): Promise<Result> {
  try {
    return await sendAsAccount<Result>(request);
  } catch (error) {
    // A failed command always gets a card; reads are reported by the screen's loader.
    if (request.method !== HTTP_METHOD.Get && !request.signal?.aborted) {
      notifyApiError(error);
    }
    throw error;
  }
}
