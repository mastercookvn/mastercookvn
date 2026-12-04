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

function stubFetch(answer: (url: string, init?: RequestInit) => Response) {
  const calls: Call[] = [];
  vi.stubGlobal(
    "fetch",
    vi.fn((url: string, init?: RequestInit) => {
      calls.push({ url, init });
      return Promise.resolve(answer(url, init));
    })
  );
  return calls;
}

// The client caches the base URL and CSRF token per module instance.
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

  it("sends writes with the session cookie, CSRF token and idempotency key", async () => {
    const calls = stubFetch((url) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url.endsWith("/auth/csrf")) {
        return json(200, { token: "t1", headerName: "X-CSRF-TOKEN" });
      }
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
    const send = calls.at(-1);
    const headers = new Headers(send?.init?.headers);
    expect(send?.url).toBe(`${BASE_URL}/api/v1/orders`);
    expect(send?.init?.credentials).toBe("include");
    expect(send?.init?.body).toBe('{"note":"x"}');
    expect(headers.get("X-CSRF-TOKEN")).toBe("t1");
    expect(headers.get("Idempotency-Key")).toBe("key-1");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("does not fetch a CSRF token for reads", async () => {
    const calls = stubFetch((url) =>
      url === "/api/config"
        ? json(200, { apiBaseUrl: BASE_URL })
        : json(200, { items: [] })
    );
    const { apiRequest, HTTP_METHOD } = await loadClient();

    await apiRequest({ method: HTTP_METHOD.Get, path: "/dishes" });

    expect(calls.map((call) => call.url)).toEqual([
      "/api/config",
      `${BASE_URL}/api/v1/dishes`,
    ]);
  });

  it("retries a write once with a fresh CSRF token after a 403", async () => {
    let tokens = 0;
    let writes = 0;
    stubFetch((url) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url.endsWith("/auth/csrf")) {
        tokens += 1;
        return json(200, { token: `t${tokens}`, headerName: "X-CSRF-TOKEN" });
      }
      writes += 1;
      return writes === 1
        ? json(403, { code: "FORBIDDEN" }, "application/problem+json")
        : new Response(null, { status: 204 });
    });
    const { apiRequest, HTTP_METHOD } = await loadClient();

    await expect(
      apiRequest({ method: HTTP_METHOD.Delete, path: "/auth/session" })
    ).resolves.toBeUndefined();
    expect(tokens).toBe(2);
    expect(writes).toBe(2);
  });

  it("turns a problem response into an ApiError with field violations", async () => {
    stubFetch((url) => {
      if (url === "/api/config") return json(200, { apiBaseUrl: BASE_URL });
      if (url.endsWith("/auth/csrf")) return json(404, {});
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
