import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { ApiError, apiErrorMessage } from "./error";

const BASE_URL = "http://api.test";

const json = (
  status: number,
  body: unknown,
  contentType = "application/json"
) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": contentType },
  });

type Call = { url: string; init: RequestInit | undefined };

const SIGNED_OUT = () =>
  json(401, { code: "UNAUTHENTICATED" }, "application/problem+json");

/** Records Spring calls only; /api/auth/token answers "signed out" unless `answer` handles it. */
function stubFetch(answer: (url: string, init?: RequestInit) => Response) {
  const calls: Call[] = [];
  vi.stubGlobal(
    "fetch",
    vi.fn((url: string, init?: RequestInit) => {
      const response = answer(url, init);
      if (url !== "/api/auth/token") calls.push({ url, init });
      return Promise.resolve(response);
    })
  );
  return calls;
}

// The client caches the base URL per module instance.
const loadClient = async () => {
  vi.resetModules();
  return { ...(await import("./client")), ...(await import("./error")) };
};

describe("buildApiUrl", () => {
  it("prefixes /api/v1, repeats arrays and drops empty values", async () => {
    const { buildApiUrl } = await loadClient();
    expect(
      buildApiUrl(`${BASE_URL}/`, "/dishes", {
        q: "gà",
        page: 0,
        available: false,
        categoryId: undefined,
        sort: "",
        status: ["PENDING", "ACCEPTED"],
      })
    ).toBe(
      `${BASE_URL}/api/v1/dishes?q=g%C3%A0&page=0&available=false&status=PENDING&status=ACCEPTED`
    );
  });
});

describe("apiRequest", () => {
  beforeEach(() => vi.unstubAllGlobals());
  afterEach(() => vi.unstubAllGlobals());

  it("sends writes cross-origin without credentials and with the idempotency key", async () => {
    const calls = stubFetch((url) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url === "/api/auth/token") return SIGNED_OUT();
      return json(201, { id: "order-1" });
    });
    const { apiRequest, HTTP_METHOD } = await loadClient();

    const order = await apiRequest<{ id: string }>({
      method: HTTP_METHOD.Post,
      path: "/orders",
      body: { note: "x" },
      idempotencyKey: "key-1",
    });

    expect(order).toEqual({ id: "order-1" });
    expect(calls.map((call) => call.url)).toEqual([
      "/api/config",
      `${BASE_URL}/api/v1/orders`,
    ]);
    const send = calls.at(-1);
    const headers = new Headers(send?.init?.headers);
    expect(send?.init?.mode).toBe("cors");
    expect(send?.init?.credentials).toBe("omit");
    expect(send?.init?.body).toBe('{"note":"x"}');
    expect(headers.get("Idempotency-Key")).toBe("key-1");
    expect(headers.get("Content-Type")).toBe("application/json");
    expect(headers.has("Authorization")).toBe(false);
  });

  it("sends the access token as a Bearer header and reuses it until it expires", async () => {
    let refreshes = 0;
    const calls = stubFetch((url) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url === "/api/auth/token") {
        refreshes += 1;
        return json(200, { accessToken: "access-1", expiresIn: 900 });
      }
      return json(200, { items: [] });
    });
    const { apiRequest, HTTP_METHOD } = await loadClient();

    await apiRequest({ method: HTTP_METHOD.Get, path: "/accounts" });
    await apiRequest({ method: HTTP_METHOD.Get, path: "/accounts" });

    expect(refreshes).toBe(1);
    for (const call of calls.slice(1)) {
      expect(new Headers(call.init?.headers).get("Authorization")).toBe(
        "Bearer access-1"
      );
    }
  });

  it("refreshes concurrent requests only once", async () => {
    let refreshes = 0;
    stubFetch((url) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url === "/api/auth/token") {
        refreshes += 1;
        return json(200, { accessToken: "access-1", expiresIn: 900 });
      }
      return json(200, {});
    });
    const { apiRequest, HTTP_METHOD } = await loadClient();

    await Promise.all(
      [1, 2, 3].map(() =>
        apiRequest({ method: HTTP_METHOD.Get, path: "/accounts" })
      )
    );

    expect(refreshes).toBe(1);
  });

  it("retries once with a fresh token after Spring rejects the access token", async () => {
    let refreshes = 0;
    const calls = stubFetch((url, init) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url === "/api/auth/token") {
        refreshes += 1;
        return json(200, {
          accessToken: `access-${refreshes}`,
          expiresIn: 900,
        });
      }
      return new Headers(init?.headers).get("Authorization") ===
        "Bearer access-1"
        ? SIGNED_OUT()
        : json(200, { id: "a-1" });
    });
    const { apiRequest, HTTP_METHOD } = await loadClient();

    await expect(
      apiRequest({ method: HTTP_METHOD.Get, path: "/accounts/a-1" })
    ).resolves.toEqual({ id: "a-1" });
    expect(refreshes).toBe(2);
    expect(calls).toHaveLength(3);
  });

  it("does not retry a 401 sent without a token", async () => {
    const calls = stubFetch((url) =>
      url === "/api/config" ? json(200, { apiBaseUrl: BASE_URL }) : SIGNED_OUT()
    );
    const { apiRequest, HTTP_METHOD } = await loadClient();

    await expect(
      apiRequest({ method: HTTP_METHOD.Get, path: "/accounts" })
    ).rejects.toMatchObject({ status: 401, code: "UNAUTHENTICATED" });
    expect(calls).toHaveLength(2);
  });

  it("does not retry a forbidden write", async () => {
    let writes = 0;
    stubFetch((url) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url === "/api/auth/token") return SIGNED_OUT();
      writes += 1;
      return json(403, { code: "FORBIDDEN" }, "application/problem+json");
    });
    const { apiRequest, HTTP_METHOD } = await loadClient();

    await expect(
      apiRequest({ method: HTTP_METHOD.Delete, path: "/accounts/a-1" })
    ).rejects.toMatchObject({ status: 403 });
    expect(writes).toBe(1);
  });

  it("turns a problem response into an ApiError with field violations", async () => {
    stubFetch((url) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url === "/api/auth/token") return SIGNED_OUT();
      return json(
        400,
        {
          status: 400,
          detail: "Dữ liệu không hợp lệ.",
          errors: [{ field: "meals[0].date", message: "Ngày đã qua." }],
        },
        "application/problem+json"
      );
    });
    const { apiRequest, ApiError, applyFieldErrors, HTTP_METHOD } =
      await loadClient();

    const error = await apiRequest({
      method: HTTP_METHOD.Post,
      path: "/estimates",
      body: {},
    }).catch((caught: unknown) => caught);

    expect(error).toBeInstanceOf(ApiError);
    expect((error as Error).message).toBe("Dữ liệu không hợp lệ.");
    const setError = vi.fn();
    expect(applyFieldErrors(error, setError)).toBe(true);
    expect(setError).toHaveBeenCalledWith("meals.0.date", {
      type: "server",
      message: "Ngày đã qua.",
    });
  });

  it("reports a missing backend URL instead of calling anything else", async () => {
    const calls = stubFetch(() =>
      json(503, {
        code: "API_URL_MISSING",
        detail: "Chưa cấu hình địa chỉ máy chủ.",
      })
    );
    const { apiRequest, HTTP_METHOD } = await loadClient();

    await expect(
      apiRequest({ method: HTTP_METHOD.Get, path: "/dishes" })
    ).rejects.toMatchObject({ status: 503, code: "API_URL_MISSING" });
    expect(calls).toHaveLength(1);
  });
});

describe("apiErrorMessage", () => {
  it("explains network failures and shows the server error reference", () => {
    expect(apiErrorMessage(new TypeError("Failed to fetch"))).toMatch(
      /Không kết nối được máy chủ/
    );
    expect(
      apiErrorMessage(
        new ApiError(500, { detail: "Lỗi hệ thống.", errorId: "abc" })
      )
    ).toBe("Lỗi hệ thống. (Mã lỗi: abc)");
  });
});
