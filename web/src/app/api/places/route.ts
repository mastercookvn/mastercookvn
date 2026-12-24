import type { NextRequest } from "next/server";

import {
  PLACE_QUERY_MIN_LENGTH,
  placeLabel,
  type PhotonFeature,
} from "@/lib/places";

const DEFAULT_PLACES_API_URL = "https://photon.komoot.io/api/";
/** West, south, east, north of Vietnam. */
const VIETNAM_BOUNDS = "102.1,8.2,109.5,23.4";
const MAX_QUERY_LENGTH = 200;

/**
 * Address suggestions from an OpenStreetMap geocoder (Photon). Proxied so the
 * provider can be swapped per deployment and never sees the visitor's IP.
 */
export async function GET(request: NextRequest) {
  const query = request.nextUrl.searchParams.get("q")?.trim() ?? "";
  if (
    query.length < PLACE_QUERY_MIN_LENGTH ||
    query.length > MAX_QUERY_LENGTH
  ) {
    return Response.json({ suggestions: [] });
  }
  const url = new URL(process.env.PLACES_API_URL || DEFAULT_PLACES_API_URL);
  url.searchParams.set("q", query);
  url.searchParams.set("limit", "6");
  url.searchParams.set("bbox", VIETNAM_BOUNDS);
  try {
    const response = await fetch(url, {
      headers: { "User-Agent": "MasterCookWeb" },
      signal: AbortSignal.timeout(5000),
    });
    if (!response.ok) {
      throw new Error(`Geocoder answered ${response.status}`);
    }
    const body = (await response.json()) as { features?: PhotonFeature[] };
    const labels = (body.features ?? []).map(placeLabel).filter(Boolean);
    return Response.json({ suggestions: [...new Set(labels)] });
  } catch (error) {
    console.error("Address suggestion failed", error);
    return Response.json({ suggestions: [] }, { status: 502 });
  }
}
