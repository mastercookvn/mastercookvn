"use client";

// In-memory placeholder for backend state, kept in localStorage so a reload or a
// second tab (staff and customer side by side) sees the same records.
import { useSyncExternalStore } from "react";

import { MENU_MODE, type MenuMode } from "@/constants/booking";
import {
  DEFAULT_BUSINESS_SETTINGS,
  type BusinessSettings,
} from "@/constants/settings";
import type { PriceProposalDecision } from "@/constants/priceProposal";
import type { RecipeLine } from "@/lib/pricing";
import type { MediaKey } from "@/lib/media";

import type { CatalogDish, MenuSet, Service } from "@/models/catalog";
import type { EquipmentPurchase, EquipmentType } from "@/models/equipment";
import type { Ingredient, Purchase } from "@/models/inventory";
import type { Staff, StaffAccount } from "@/models/people";

import type { BackendState, Instant } from "./backend/types";

/** One meal of the booking form, kept in the browser until the order is sent (UC-DT-02 5a). */
export type BookingMeal = {
  name: string;
  eventType: string;
  /** Solar date, dd/MM/yyyy. A lunar pick is converted before it lands here. */
  date: string;
  startTime: string;
  endTime: string;
  address: string;
  servingTables: number;
  setupTables: number;
  mode: MenuMode;
  setId: string;
  dishIds: string[];
  services: { serviceId: string; quantity: number }[];
};

/** Mirrors the API's BusinessSettingsView: current values and who last changed them. */
export type BusinessSettingsRecord = {
  values: BusinessSettings;
  effectiveAt: Instant | null;
  updatedBy: string | null;
};

export type BookingContact = {
  name: string;
  phone: string;
  note: string;
};

const NEW_BOOKING_MEAL: BookingMeal = {
  name: "",
  eventType: "",
  date: "",
  startTime: "17:30",
  endTime: "20:30",
  address: "",
  servingTables: 10,
  setupTables: 10,
  mode: MENU_MODE.Set,
  setId: "",
  dishIds: [],
  services: [],
};

const EMPTY_BACKEND: BackendState = {
  orders: [],
  meals: [],
  contracts: [],
  confirmations: [],
  addenda: [],
  transactions: [],
  cancellations: [],
  settlements: [],
  reservations: [],
  issues: [],
  countReports: [],
  staffAssignments: [],
  reviews: [],
};

const INITIAL_STATE = {
  ...EMPTY_BACKEND,
  businessSettings: {
    values: DEFAULT_BUSINESS_SETTINGS,
    effectiveAt: null,
    updatedBy: null,
  } as BusinessSettingsRecord,
  estimate: [NEW_BOOKING_MEAL],
  periodClosed: false,
  priceDecisions: {} as Record<number, PriceProposalDecision>,
  dishes: [] as CatalogDish[],
  menuSets: [] as MenuSet[],
  services: [] as Service[],
  staff: [] as Staff[],
  staffAccounts: [] as StaffAccount[],
  ingredients: [] as Ingredient[],
  recipes: {} as Record<string, RecipeLine[]>,
  purchases: [] as Purchase[],
  equipment: [] as EquipmentType[],
  equipmentPurchases: [] as EquipmentPurchase[],
  /** Photos uploaded in this browser, by media key, until the presigned upload API exists. */
  mediaUploads: {} as Record<MediaKey, string>,
  bookingContact: { name: "", phone: "", note: "" } as BookingContact,
  /** Kept across retries of one booking until it is accepted, so a resend cannot create a second order. */
  bookingSubmissionKey: null as string | null,
};

export type DemoState = typeof INITIAL_STATE;

const DRAFT_KEY = "mastercook.booking-draft.v5";
const STATE_KEY = "mastercook.demo-state.v5";

let state = INITIAL_STATE;
let loaded = false;
const listeners = new Set<() => void>();

const notify = () => listeners.forEach((listener) => listener());

function readSavedState(): Partial<DemoState> {
  try {
    const saved = window.localStorage.getItem(STATE_KEY);
    return saved ? (JSON.parse(saved) as Partial<DemoState>) : {};
  } catch (error) {
    console.warn("Ignoring unreadable demo state", error);
    return {};
  }
}

function loadSavedState() {
  if (loaded || typeof window === "undefined") return;
  loaded = true;
  state = { ...state, ...readSavedState() };
  try {
    const draft = window.localStorage.getItem(DRAFT_KEY);
    if (draft)
      state = { ...state, estimate: JSON.parse(draft) as BookingMeal[] };
  } catch (error) {
    console.warn("Ignoring unreadable estimate draft", error);
  }
  window.addEventListener("storage", (event) => {
    if (event.key !== STATE_KEY) return;
    state = { ...INITIAL_STATE, estimate: state.estimate, ...readSavedState() };
    notify();
  });
}

function saveState() {
  const { estimate, ...rest } = state;
  try {
    window.localStorage.setItem(STATE_KEY, JSON.stringify(rest));
    window.localStorage.setItem(DRAFT_KEY, JSON.stringify(estimate));
  } catch (error) {
    // Usually the storage quota after several photo uploads; the state stays in memory.
    console.warn("Could not save demo state", error);
  }
}

function subscribe(listener: () => void) {
  loadSavedState();
  listeners.add(listener);
  listener();
  return () => {
    listeners.delete(listener);
  };
}

export function updateDemoState(patch: Partial<DemoState>) {
  // A write before any component subscribed must not replace saved records with the empty state.
  loadSavedState();
  state = { ...state, ...patch };
  saveState();
  notify();
}

/** Returns the current state, for event handlers that build the next patch. */
export function readDemoState(): DemoState {
  loadSavedState();
  return state;
}

export function resetDemoState() {
  state = INITIAL_STATE;
  saveState();
  notify();
}

export function useDemoState<T>(selector: (current: DemoState) => T): T {
  return useSyncExternalStore(
    subscribe,
    () => selector(state),
    () => selector(INITIAL_STATE)
  );
}

/** False until this browser's saved state is read, so pages do not report missing records too early. */
export function useDemoLoaded(): boolean {
  return useSyncExternalStore(
    subscribe,
    () => loaded,
    () => false
  );
}

export function selectEstimateSet(setId: string) {
  const [first, ...rest] = state.estimate;
  updateDemoState({
    estimate: [{ ...first, mode: MENU_MODE.Set, setId }, ...rest],
  });
}

export { EMPTY_BACKEND, NEW_BOOKING_MEAL };
