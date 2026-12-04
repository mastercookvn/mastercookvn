"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";

import { ROUTES } from "@/constants/routes";
import { env } from "@/lib/env";
import { encodeFlash, FLASH_COOKIE, type FlashKey } from "@/lib/flash";
import { encodeSession, SESSION_COOKIE, type Session } from "@/lib/session";

import { DEV_ADMIN_ACCOUNT } from "./devAccount";
import {
  firstFieldErrors,
  loginSchema,
  registerSchema,
  type FieldErrors,
} from "./schemas";

export type AuthFormState = { error?: string; fieldErrors?: FieldErrors };

const normalizePhone = (phone: string) => phone.replaceAll(" ", "");

async function writeSession(session: Session) {
  const store = await cookies();
  store.set(SESSION_COOKIE, encodeSession(session), {
    httpOnly: true,
    sameSite: "lax",
    path: "/",
  });
}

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

const DEMO_MODE = env.NEXT_PUBLIC_SHOW_SAMPLE_ACCOUNTS === "true";

const CUSTOMER_PLACEHOLDER_NAME = "Khách hàng";

function sessionForPhone(phone: string): Session {
  const isDevAdmin =
    DEMO_MODE &&
    normalizePhone(phone) === normalizePhone(DEV_ADMIN_ACCOUNT.phone);
  return isDevAdmin
    ? {
        kind: "staff",
        name: DEV_ADMIN_ACCOUNT.name,
        phone: DEV_ADMIN_ACCOUNT.phone,
        roles: DEV_ADMIN_ACCOUNT.roles,
      }
    : { kind: "customer", name: CUSTOMER_PLACEHOLDER_NAME, phone };
}

// Placeholder for POST /auth/login: any password passes; the dev admin phone opens the workspace.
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

  const session = sessionForPhone(parsed.data.phone);

  await writeSession(session);
  await writeFlash("login", session.name);
  redirect(landingPage(session, safeNext(formData.get("next"))));
}

export async function signInAsDevAdmin(formData: FormData) {
  if (!DEMO_MODE) return;
  const session = sessionForPhone(DEV_ADMIN_ACCOUNT.phone);

  await writeSession(session);
  await writeFlash("login", session.name);
  redirect(landingPage(session, safeNext(formData.get("next"))));
}

// Placeholder for POST /auth/registrations.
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
  const { name, phone } = parsed.data;

  await writeSession({ kind: "customer", name, phone });
  await writeFlash("register", name);
  redirect(ROUTES.account);
}

export async function logout(redirectTo: string) {
  const store = await cookies();
  store.delete(SESSION_COOKIE);
  await writeFlash("logout");
  redirect(redirectTo);
}
