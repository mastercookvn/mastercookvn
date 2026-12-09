import "server-only";

import { HTTP_METHOD } from "./client";
import type { BodyOf, ResultOf } from "./operations";
import { serverApiRequest } from "./server";

// UC-TK-02 token lifecycle. Server-only: the refresh token must never reach
// browser JavaScript, so these calls run in Server Actions and route handlers.

export type LoginTokens = ResultOf<"signIn">;

/**
 * UC-TK-01. Creates or links the Customer by phone and signs in at once (201 LoginTokens).
 * A name that does not match the existing profile answers CUSTOMER_PROFILE_CONFLICT (409).
 */
export const registerCustomer = (body: BodyOf<"registerCustomer">) =>
  serverApiRequest<LoginTokens>({
    method: HTTP_METHOD.Post,
    path: "/auth/registrations",
    body,
  });

/** INVALID_CREDENTIALS (401) covers a wrong password and a locked account alike. */
export const signIn = (body: BodyOf<"signIn">) =>
  serverApiRequest<LoginTokens>({
    method: HTTP_METHOD.Post,
    path: "/auth/session",
    body,
  });

/** Single use: the answer carries a new refresh token. A replay revokes the whole family (INVALID_REFRESH_TOKEN). */
export const refreshTokens = (refreshToken: string) =>
  serverApiRequest<ResultOf<"refreshAccess">>({
    method: HTTP_METHOD.Post,
    path: "/auth/refresh",
    body: { refreshToken } satisfies BodyOf<"refreshAccess">,
  });

/** Revokes the token family; an unknown token is a no-op. */
export const signOut = (refreshToken: string) =>
  serverApiRequest<void>({
    method: HTTP_METHOD.Delete,
    path: "/auth/session",
    body: { refreshToken } satisfies BodyOf<"signOut">,
  });
