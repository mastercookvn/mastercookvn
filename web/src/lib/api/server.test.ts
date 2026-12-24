import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("server-only", () => ({}));

import { GET } from "@/app/api/config/route";

import { HTTP_METHOD } from "./client";
import { apiPublicUrl, serverApiRequest } from "./server";

vi.mock("next/server", () => ({ connection: vi.fn() }));

describe("server API routing", () => {
  const fetchMock = vi.fn();
  const request = { method: HTTP_METHOD.Post, path: "/auth/session" };

  beforeEach(() => {
    vi.stubEnv("API_PUBLIC_URL", "https://api.example.com");
    vi.stubEnv("API_INTERNAL_URL", undefined);
    vi.stubGlobal("fetch", fetchMock);
    fetchMock.mockReset();
    fetchMock.mockImplementation(async () =>
      Response.json({ accessToken: "access" })
    );
  });

  afterEach(() => {
    vi.unstubAllEnvs();
    vi.unstubAllGlobals();
  });

  it("uses the public URL when no internal URL is configured", async () => {
    await serverApiRequest(request);

    expect(fetchMock).toHaveBeenCalledWith(
      "https://api.example.com/api/v1/auth/session",
      expect.any(Object)
    );
  });

  it("uses the internal URL for authentication without exposing it to the browser", async () => {
    vi.stubEnv("API_INTERNAL_URL", "http://backend:8080");

    await serverApiRequest(request);

    expect(fetchMock).toHaveBeenCalledWith(
      "http://backend:8080/api/v1/auth/session",
      expect.any(Object)
    );
    expect(apiPublicUrl()).toBe("https://api.example.com");
    const response = await GET();
    expect(await response.json()).toEqual({
      apiBaseUrl: "https://api.example.com",
    });
    expect(response.headers.get("Cache-Control")).toBe("no-store");
  });

  it("reads the internal URL at request time", async () => {
    vi.stubEnv("API_INTERNAL_URL", "http://backend:8080");
    await serverApiRequest(request);
    vi.stubEnv("API_INTERNAL_URL", "http://other-backend:8080");
    await serverApiRequest(request);

    expect(fetchMock.mock.calls.map(([url]) => url)).toEqual([
      "http://backend:8080/api/v1/auth/session",
      "http://other-backend:8080/api/v1/auth/session",
    ]);
  });

  it("rejects an invalid internal URL without sending authentication to the public URL", async () => {
    vi.stubEnv("API_INTERNAL_URL", "invalid");

    await expect(serverApiRequest(request)).rejects.toMatchObject({
      status: 503,
      code: "API_URL_MISSING",
    });
    expect(fetchMock).not.toHaveBeenCalled();
  });
});
