"use client";

import { useSyncExternalStore } from "react";

import { pendingSpotlight, subscribeSpotlight } from "@/lib/spotlight";

/** Element id the site search is waiting to show, if any. */
export const useSpotlightTarget = () =>
  useSyncExternalStore(subscribeSpotlight, pendingSpotlight, () => null);
