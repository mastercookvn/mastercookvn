"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";

import { ROUTES } from "@/constants/routes";
import { registerCustomer, signIn, signOut } from "@/lib/api/accountTokens";
import { API_ERROR_CODE, apiErrorMessage, ApiError } from "@/lib/api/error";
import { clearLogin, readRefreshToken, saveLogin } from "@/lib/auth";
import { validationMessage } from "@/lib/api/errorText";
import { encodeFlash, FLASH_COOKIE, type FlashKey } from "@/lib/flash";
import { sessionFromAccount, type Session } from "@/lib/session";

import {
  firstFieldErrors,
  loginSchema,
  registerSchema,
  type FieldErrors,
} from "./schemas";

export type AuthFormState = { error?: string; fieldErrors?: FieldErrors };

async function writeFlash(key: FlashKey, name?: string) {
  const store = await cookies();
  // Read and cleared by the toast on the next page, so not httpOnly.
  store.set(FLASH_COOKIE, encodeFlash({ key, name }), {
    sameSite: "lax",
    path: "/",
    maxAge: 60,
  });
}

function safeNext(value: FormDataEntryValue | null) {
  return typeof value === "string" &&
    value.startsWith("/") &&
    !value.startsWith("//")
    ? value
    : null;
}

function landingPage(session: Session, next: string | null) {
  const nextIsWorkspace = next?.startsWith(ROUTES.workspace) ?? false;
  if (session.kind === "staff") {
    return nextIsWorkspace ? (next as string) : ROUTES.workspace;
  }
  return next && !nextIsWorkspace ? next : ROUTES.account;
}

/** UC-TK-02. Spring answers a wrong password and a locked account with the same INVALID_CREDENTIALS. */
export async function login(
  _previous: AuthFormState,
  formData: FormData
): Promise<AuthFormState> {
  const parsed = loginSchema.safeParse({
    phone: formData.get("phone"),
    password: formData.get("password"),
  });
  if (!parsed.success) {
    return { fieldErrors: firstFieldErrors(parsed.error) };
  }

  let session: Session;
  try {
    const tokens = await signIn(parsed.data);
    await saveLogin(tokens);
    session = sessionFromAccount(tokens.account ?? {});
  } catch (error) {
    if (!(error instanceof ApiError) || error.status >= 500) {
      console.error("Sign-in failed", error);
    }
    return { error: apiErrorMessage(error) };
  }

  await writeFlash("login", session.name);
  redirect(landingPage(session, safeNext(formData.get("next"))));
}

/** UC-TK-01. Spring creates or links the Customer and answers with tokens, so registering also signs in. */
export async function register(
  _previous: AuthFormState,
  formData: FormData
): Promise<AuthFormState> {
  const parsed = registerSchema.safeParse({
    name: formData.get("name"),
    phone: formData.get("phone"),
    password: formData.get("password"),
    confirmPassword: formData.get("confirmPassword"),
  });
  if (!parsed.success) {
    return { fieldErrors: firstFieldErrors(parsed.error) };
  }
  const { name, phone, password } = parsed.data;

  let session: Session;
  try {
    const tokens = await registerCustomer({ name, phone, password });
    await saveLogin(tokens);
    session = sessionFromAccount(tokens.account ?? {});
  } catch (error) {
    if (!(error instanceof ApiError) || error.status >= 500) {
      console.error("Registration failed", error);
      return { error: apiErrorMessage(error) };
    }
    if (error.code === API_ERROR_CODE.InvalidPhone) {
      return { fieldErrors: { phone: error.message } };
    }
    if (error.code === API_ERROR_CODE.PasswordPolicyViolation) {
      return { fieldErrors: { password: error.message } };
    }
    if (error.violations.length > 0) {
      return {
        fieldErrors: Object.fromEntries(
          error.violations.map((violation) => [
            violation.field,
            validationMessage(violation.message ?? ""),
          ])
        ),
      };
    }
    return { error: apiErrorMessage(error) };
  }

  await writeFlash("register", session.name);
  redirect(ROUTES.account);
}

/** Spring revokes every token family after a password change, so the login here is already dead. */
export async function endSessionAfterPasswordChange(returnTo: string) {
  await clearLogin();
  await writeFlash("passwordChanged");
  const next = safeNext(returnTo);
  redirect(
    next ? `${ROUTES.login}?next=${encodeURIComponent(next)}` : ROUTES.login
  );
}

/** Revokes the token family in Spring, then forgets the login here even if Spring is unreachable. */
export async function logout(redirectTo: string) {
  const refreshToken = await readRefreshToken();
  if (refreshToken) {
    try {
      await signOut(refreshToken);
    } catch (error) {
      console.error("Revoking the refresh token failed", error);
    }
  }
  await clearLogin();
  await writeFlash("logout");
  redirect(redirectTo);
}
