import "server-only";

import { HTTP_METHOD } from "./client";
import type { BodyOf, ResultOf } from "./operations";
import { serverApiRequest } from "./server";

// UC-TK-02 token lifecycle. Server-only: the refresh token must never reach
// browser JavaScript, so these calls run in Server Actions and route handlers.

export type LoginTokens = ResultOf<"signIn">;

/** INVALID_CREDENTIALS (401) covers a wrong password and a locked account alike. */
export const signIn = (body: BodyOf<"signIn">) =>
  serverApiRequest<LoginTokens>({
    method: HTTP_METHOD.Post,
    path: "/auth/session",
    body,
  });

/** Single use: the answer carries a new refresh token. A replay revokes the whole family (INVALID_REFRESH_TOKEN). */
export const refreshTokens = (refreshToken: string) =>
  serverApiRequest<ResultOf<"refresh">>({
    method: HTTP_METHOD.Post,
    path: "/auth/refresh",
    body: { refreshToken } satisfies BodyOf<"refresh">,
  });

/** Revokes the token family; an unknown token is a no-op. */
export const signOut = (refreshToken: string) =>
  serverApiRequest<void>({
    method: HTTP_METHOD.Delete,
    path: "/auth/session",
    body: { refreshToken } satisfies BodyOf<"signOut">,
  });
