"use client";

import { apiErrorMessage } from "@/lib/api/error";
import { newIdempotencyKey } from "@/lib/api/client";

import { refreshRemote } from "./sync";

export type Outcome<Value = void> =
  { ok: true; value: Value } | { ok: false; errors: string[] };

const keys = new Map<string, string>();

/** One key per user action: a retry of the same request reuses it until it succeeds. */
export async function once<Value>(
  action: string,
  input: unknown,
  send: (idempotencyKey: string) => Promise<Value>
): Promise<Value> {
  const signature = `${action}:${JSON.stringify(input)}`;
  const key = keys.get(signature) ?? newIdempotencyKey();
  keys.set(signature, key);
  const value = await send(key);
  keys.delete(signature);
  return value;
}

/** Runs one write against the API, then reloads so every screen shows the server's result. */
export async function mutate<Value>(
  work: () => Promise<Value>
): Promise<Outcome<Value>> {
  try {
    const value = await work();
    await refreshRemote();
    return { ok: true, value };
  } catch (error) {
    console.error("The API refused a change", error);
    // A multi-step write may have partly happened.
    await refreshRemote();
    return { ok: false, errors: [apiErrorMessage(error)] };
  }
}
