"use client";

import { useEffect, useState } from "react";

import type { Session } from "@/lib/session";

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
