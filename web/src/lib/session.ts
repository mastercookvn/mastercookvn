import { ALL_ROLES, type Role } from "@/constants/roles";
import type { components } from "@/lib/api/schema";

export const SESSION_COOKIE = "session";

export type Session =
  | { kind: "customer"; name: string; phone: string }
  | { kind: "staff"; name: string; phone: string; roles: Role[] };

export function encodeSession(session: Session) {
  return encodeURIComponent(JSON.stringify(session));
}

export function parseSession(raw: string | undefined): Session | null {
  if (!raw) return null;
  try {
    return JSON.parse(decodeURIComponent(raw)) as Session;
  } catch (error) {
    console.warn("Ignoring an unreadable session cookie", error);
    return null;
  }
}

type AccountView = components["schemas"]["AccountView"];

const isStaffRole = (role: string): role is Role =>
  (ALL_ROLES as readonly string[]).includes(role);

/** Staff roles win: an employee who also books as a customer works in the workspace. */
export function sessionFromAccount(account: AccountView): Session {
  const name = account.displayName ?? "";
  const phone = account.phone ?? "";
  const roles = (account.roles ?? []).filter(isStaffRole);
  return roles.length > 0
    ? { kind: "staff", name, phone, roles }
    : { kind: "customer", name, phone };
}
