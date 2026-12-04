import { ApiError, type ApiProblem } from "./error";

/**
 * Browser-side client for the Spring API. Requests go straight to Spring with
 * the session cookie; the base URL comes from /api/config at runtime.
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

type CsrfToken = { token: string; headerName: string };

const CONFIG_ENDPOINT = "/api/config";

const CSRF_PATH = "/auth/csrf";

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

async function problemFrom(response: Response): Promise<ApiError> {
  const isJson = /json/.test(response.headers.get("Content-Type") ?? "");
  const problem: ApiProblem = isJson
    ? ((await response.json()) as ApiProblem)
    : { status: response.status, title: response.statusText };
  return new ApiError(response.status, problem);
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

let csrfRequest: Promise<CsrfToken | null> | null = null;

function csrfToken(baseUrl: string): Promise<CsrfToken | null> {
  csrfRequest ??= fetch(buildApiUrl(baseUrl, CSRF_PATH), {
    credentials: "include",
    cache: "no-store",
  })
    .then(async (response) => {
      // The DB-free api-review profile has no CSRF protection and no token endpoint.
      if (response.status === 404) return null;
      if (!response.ok) throw await problemFrom(response);
      return (await response.json()) as CsrfToken;
    })
    .catch((error: unknown) => {
      csrfRequest = null;
      throw error;
    });
  return csrfRequest;
}

async function send(baseUrl: string, request: ApiRequest): Promise<Response> {
  const headers = new Headers({ Accept: "application/json" });
  const isFormData = request.body instanceof FormData;
  if (request.body !== undefined && !isFormData) {
    headers.set("Content-Type", "application/json");
  }
  if (request.idempotencyKey) {
    headers.set(IDEMPOTENCY_HEADER, request.idempotencyKey);
  }
  if (request.method !== HTTP_METHOD.Get) {
    const csrf = await csrfToken(baseUrl);
    if (csrf) headers.set(csrf.headerName, csrf.token);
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
    credentials: "include",
    cache: "no-store",
    signal: request.signal,
  });
}

/** Calls Spring and returns the parsed body; throws ApiError on any non-2xx answer. */
export async function apiRequest<Result>(request: ApiRequest): Promise<Result> {
  const baseUrl = await apiBaseUrl();
  let response = await send(baseUrl, request);

  // Spring answers a stale CSRF token with the same 403 as a missing role, so
  // a write gets one retry with a fresh token; a real 403 simply repeats.
  if (response.status === 403 && request.method !== HTTP_METHOD.Get) {
    csrfRequest = null;
    response = await send(baseUrl, request);
  }

  if (!response.ok) throw await problemFrom(response);
  if (response.status === 204) return undefined as Result;
  return (await response.json()) as Result;
}
