"use client";

import type { BusinessSettings } from "@/constants/settings";
import { useDemoLoaded, useDemoState } from "@/lib/demoStore";

// Reads the demo store until GET /business-settings (staff) and
// GET /booking-policy (public) are implemented by the backend.
/** Current TS01–TS27 values as the manager last saved them. */
export function useBusinessSettings(): BusinessSettings {
  return useDemoState((state) => state.businessSettings.values);
}

/** Null until this browser's saved values are read, so pages never show stale numbers. */
export function useLoadedBusinessSettings(): BusinessSettings | null {
  const settings = useBusinessSettings();
  return useDemoLoaded() ? settings : null;
}
