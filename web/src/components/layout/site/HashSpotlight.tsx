"use client";

import { useEffect } from "react";

import { spotlight } from "@/lib/spotlight";

/** Shared links such as /menu?tab=sets#set-1 land on the card, even after it loads. */
export function HashSpotlight() {
  useEffect(() => {
    const spotlightHash = () => {
      const id = decodeURIComponent(window.location.hash.slice(1));
      if (id) spotlight(id);
    };
    spotlightHash();
    window.addEventListener("hashchange", spotlightHash);
    return () => window.removeEventListener("hashchange", spotlightHash);
  }, []);
  return null;
}
