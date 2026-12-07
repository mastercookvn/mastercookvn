import "server-only";

import { cookies } from "next/headers";

import type { Role } from "@/constants/roles";

import type { LoginTokens } from "./api/accountTokens";
import {
  encodeSession,
  parseSession,
  sessionFromAccount,
  SESSION_COOKIE,
  type Session,
} from "./session";

export const REFRESH_TOKEN_COOKIE = "refresh_token";

/** Mirrors TokenLifecycleService.REFRESH_LIFETIME in the backend (30 days). */
const REFRESH_TOKEN_MAX_AGE_SECONDS = 30 * 24 * 60 * 60;

/** Only same-origin fetches and Server Actions need the login cookies, so they never leave on cross-site requests. */
const LOGIN_COOKIE_OPTIONS = {
  httpOnly: true,
  secure: process.env.NODE_ENV === "production",
  sameSite: "strict",
  path: "/",
  maxAge: REFRESH_TOKEN_MAX_AGE_SECONDS,
} as const;

export async function readRefreshToken(): Promise<string | null> {
  const store = await cookies();
  return store.get(REFRESH_TOKEN_COOKIE)?.value ?? null;
}

/** Keeps the rotated refresh token and the account it belongs to. The access token stays with the caller. */
export async function saveLogin(tokens: LoginTokens) {
  if (!tokens.refreshToken || !tokens.account) {
    throw new Error("Login answer is missing the refresh token or account");
  }
  const store = await cookies();
  store.set(REFRESH_TOKEN_COOKIE, tokens.refreshToken, LOGIN_COOKIE_OPTIONS);
  store.set(
    SESSION_COOKIE,
    encodeSession(sessionFromAccount(tokens.account)),
    LOGIN_COOKIE_OPTIONS
  );
}

export async function clearLogin() {
  const store = await cookies();
  store.delete(REFRESH_TOKEN_COOKIE);
  store.delete(SESSION_COOKIE);
}

// Placeholder until the backend session lands (V11). The cookie holds no secret.
export async function getSession(): Promise<Session | null> {
  const store = await cookies();
  return parseSession(store.get(SESSION_COOKIE)?.value);
}

export async function getStaffSession() {
  const session = await getSession();
  return session?.kind === "staff" ? session : null;
}

export async function getStaffRoles(): Promise<Role[]> {
  const session = await getStaffSession();
  return session?.roles ?? [];
}
