"use client";

import { useEffect } from "react";

import { sweep } from "@/lib/backend/client";

const SWEEP_INTERVAL_MS = 30_000;

/** Stands in for the server-side expiry check until the API exists. */
export function BackendClock() {
  useEffect(() => {
    sweep();
    const timer = window.setInterval(sweep, SWEEP_INTERVAL_MS);
    return () => window.clearInterval(timer);
  }, []);
  return null;
}
