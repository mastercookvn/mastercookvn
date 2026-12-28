"use client";

import { apiErrorMessage } from "@/lib/api/error";
import { updateDemoState, type DemoState } from "@/lib/demoStore";
import { notifyApiError } from "@/lib/errorNotices";
import type { Session } from "@/lib/session";

import { forgetRecipes, loadRemoteState } from "./load";

let running: Promise<void> | null = null;
let queued = false;
let owner: string | null = null;

async function readSession(): Promise<Session | null> {
  const response = await fetch("/api/session", { cache: "no-store" });
  return response.ok ? ((await response.json()) as Session | null) : null;
}

const EMPTY_RECORDS = {
  orders: [],
  meals: [],
  contracts: [],
  confirmations: [],
  addenda: [],
  transactions: [],
  cancellations: [],
  settlements: [],
  settlementViews: {},
  issues: [],
  countReports: [],
  staffAssignments: [],
  reviews: [],
  staff: [],
  ingredients: [],
  recipes: {},
  equipment: [],
} satisfies Partial<DemoState>;

async function load() {
  try {
    const session = await readSession();
    const next = session ? `${session.kind}:${session.phone}` : "guest";
    // Never show one account's records to the next one while its own load.
    if (owner !== null && owner !== next) {
      forgetRecipes();
      updateDemoState(EMPTY_RECORDS);
    }
    owner = next;
    const records = await loadRemoteState(session);
    updateDemoState({ ...records, syncError: null, synced: true });
  } catch (error) {
    console.error("Could not load records from the API", error);
    notifyApiError(error);
    updateDemoState({ syncError: apiErrorMessage(error), synced: true });
  }
}

/** Reloads every record. A call made while one is running is answered by one more pass. */
export function refreshRemote(): Promise<void> {
  if (running) {
    queued = true;
    return running;
  }
  running = (async () => {
    do {
      queued = false;
      await load();
    } while (queued);
  })().finally(() => {
    running = null;
  });
  return running;
}
