"use client";

// What the screens show, held in memory and filled from the API by lib/remote.
// Only the unsent booking draft is kept in the browser.
import { useSyncExternalStore } from "react";

import { MENU_MODE, type MenuMode } from "@/constants/booking";
import {
  DEFAULT_BUSINESS_SETTINGS,
  type BusinessSettings,
} from "@/constants/settings";
import type { RecipeLine } from "@/lib/pricing";

import type { CatalogDish, MenuSet, Service } from "@/models/catalog";
import type { EquipmentType } from "@/models/equipment";
import type { Ingredient } from "@/models/inventory";
import type { Staff } from "@/models/people";

import type { BackendState, Instant, SettlementAmounts } from "./backend/types";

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
  dishNames?: Record<string, string>;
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
  /** Money position of each contracted meal, as the API computes it. */
  settlementViews: {} as Record<string, SettlementAmounts>,
  categories: [] as { id: string; name: string }[],
  synced: false,
  syncError: null as string | null,
  businessSettings: {
    values: DEFAULT_BUSINESS_SETTINGS,
    effectiveAt: null,
    updatedBy: null,
  } as BusinessSettingsRecord,
  estimate: [NEW_BOOKING_MEAL],
  dishes: [] as CatalogDish[],
  menuSets: [] as MenuSet[],
  services: [] as Service[],
  staff: [] as Staff[],
  ingredients: [] as Ingredient[],
  recipes: {} as Record<string, RecipeLine[]>,
  equipment: [] as EquipmentType[],
  bookingContact: { name: "", phone: "", note: "" } as BookingContact,
};

export type DemoState = typeof INITIAL_STATE;

const DRAFT_KEY = "mastercook.booking-draft.v6";

let state = INITIAL_STATE;
let restored = false;
const listeners = new Set<() => void>();

const notify = () => listeners.forEach((listener) => listener());

function loadDraft() {
  if (restored || typeof window === "undefined") return;
  restored = true;
  try {
    const draft = window.localStorage.getItem(DRAFT_KEY);
    if (draft) {
      state = {
        ...state,
        ...(JSON.parse(draft) as Pick<
          DemoState,
          "estimate" | "bookingContact"
        >),
      };
    }
  } catch (error) {
    console.warn("Ignoring unreadable booking draft", error);
  }
}

function saveDraft() {
  const { estimate, bookingContact } = state;
  try {
    window.localStorage.setItem(
      DRAFT_KEY,
      JSON.stringify({ estimate, bookingContact })
    );
  } catch (error) {
    console.warn("Could not save the booking draft", error);
  }
}

function subscribe(listener: () => void) {
  loadDraft();
  listeners.add(listener);
  listener();
  return () => {
    listeners.delete(listener);
  };
}

export function updateDemoState(patch: Partial<DemoState>) {
  // A write before any component subscribed must not replace the saved draft.
  loadDraft();
  state = { ...state, ...patch };
  if (patch.estimate || patch.bookingContact) saveDraft();
  notify();
}

/** Returns the current state, for event handlers that build the next patch. */
export function readDemoState(): DemoState {
  loadDraft();
  return state;
}

export function useDemoState<T>(selector: (current: DemoState) => T): T {
  return useSyncExternalStore(
    subscribe,
    () => selector(state),
    () => selector(INITIAL_STATE)
  );
}

/** False until the first load from the API, so pages do not report missing records too early. */
export function useDemoLoaded(): boolean {
  return useSyncExternalStore(
    subscribe,
    () => state.synced,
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
