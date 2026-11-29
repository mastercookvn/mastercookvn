"use client";

import { useEffect, useState } from "react";

import { readDemoState, updateDemoState } from "@/lib/demoStore";
import type { Session } from "@/lib/session";

import { reconcile, type ActionOutcome, type Context } from "./actions";
import { instantOf } from "./rules";
import type { Instant } from "./types";

export const nowInstant = (): Instant => instantOf(new Date());

let sessionRequest: Promise<Session | null> | null = null;

function loadSession() {
  sessionRequest ??= fetch("/api/session", { cache: "no-store" })
    .then((response) =>
      response.ok ? (response.json() as Promise<Session | null>) : null
    )
    .catch((error: unknown) => {
      console.warn("Could not read the session", error);
      sessionRequest = null;
      return null;
    });
  return sessionRequest;
}

/** The signed-in person, or null while loading and for guests. */
export function useSession(): Session | null {
  const [session, setSession] = useState<Session | null>(null);
  useEffect(() => {
    let alive = true;
    void loadSession().then((value) => {
      if (alive) setSession(value);
    });
    return () => {
      alive = false;
    };
  }, []);
  return session;
}

/** Runs an action on the current state and saves its patch. */
export function dispatch<Input, Value>(
  action: (
    state: ReturnType<typeof readDemoState>,
    input: Input,
    ctx: Context
  ) => ActionOutcome<Value>,
  input: Input,
  actor: string
): ActionOutcome<Value> {
  const outcome = action(readDemoState(), input, { now: nowInstant(), actor });
  if (outcome.ok && Object.keys(outcome.patch).length) {
    updateDemoState(outcome.patch);
  }
  return outcome;
}

/** Applies the time-driven transitions: contract expiry and lapsed reservations (BR07). */
export function sweep() {
  const state = readDemoState();
  const next = reconcile(state, nowInstant());
  const patch = Object.fromEntries(
    Object.entries(next).filter(
      ([key, value]) => value !== state[key as keyof typeof state]
    )
  );
  if (Object.keys(patch).length) updateDemoState(patch);
}
