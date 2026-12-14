import { beforeEach, describe, expect, it, vi } from "vitest";

import { ApiError } from "@/lib/api/error";

const mocks = vi.hoisted(() => ({
  signIn: vi.fn(),
  signOut: vi.fn(),
  saveLogin: vi.fn(),
  clearLogin: vi.fn(),
  readRefreshToken: vi.fn(),
  setCookie: vi.fn(),
  redirect: vi.fn((url: string) => {
    throw new Error(`redirect:${url}`);
  }),
}));

vi.mock("server-only", () => ({}));
vi.mock("next/headers", () => ({
  cookies: async () => ({ set: mocks.setCookie, delete: vi.fn() }),
}));
vi.mock("next/navigation", () => ({ redirect: mocks.redirect }));
vi.mock("@/lib/api/accountTokens", () => ({
  signIn: mocks.signIn,
  signOut: mocks.signOut,
}));
vi.mock("@/lib/auth", () => ({
  saveLogin: mocks.saveLogin,
  clearLogin: mocks.clearLogin,
  readRefreshToken: mocks.readRefreshToken,
}));

const { endSessionAfterPasswordChange, login, logout } =
  await import("./actions");

const form = (fields: Record<string, string>) => {
  const data = new FormData();
  for (const [name, value] of Object.entries(fields)) data.set(name, value);
  return data;
};

const tokens = (roles: string[]) => ({
  accessToken: "access",
  tokenType: "Bearer",
  expiresIn: 900,
  refreshToken: "refresh",
  account: { displayName: "Minh", phone: "0907654321", roles },
});

describe("login", () => {
  beforeEach(() => vi.clearAllMocks());

  it("signs in with Spring, keeps the tokens and opens the workspace for staff", async () => {
    mocks.signIn.mockResolvedValue(tokens(["ACCOUNTANT"]));

    await expect(
      login({}, form({ phone: "0907654321", password: "secret-1" }))
    ).rejects.toThrow("redirect:/admin");

    expect(mocks.signIn).toHaveBeenCalledWith({
      phone: "0907654321",
      password: "secret-1",
    });
    expect(mocks.saveLogin).toHaveBeenCalledWith(tokens(["ACCOUNTANT"]));
  });

  it("sends a customer back to the page that asked for sign-in", async () => {
    mocks.signIn.mockResolvedValue(tokens(["CUSTOMER"]));

    await expect(
      login(
        {},
        form({ phone: "0907654321", password: "secret-1", next: "/booking" })
      )
    ).rejects.toThrow("redirect:/booking");
  });

  it("shows Spring's message for wrong credentials and keeps no login", async () => {
    mocks.signIn.mockRejectedValue(
      new ApiError(401, {
        code: "INVALID_CREDENTIALS",
        detail: "Số điện thoại hoặc mật khẩu không đúng.",
      })
    );

    await expect(
      login({}, form({ phone: "0907654321", password: "wrong" }))
    ).resolves.toEqual({ error: "Số điện thoại hoặc mật khẩu không đúng." });
    expect(mocks.saveLogin).not.toHaveBeenCalled();
    expect(mocks.redirect).not.toHaveBeenCalled();
  });

  it("does not call Spring when the form is invalid", async () => {
    const state = await login({}, form({ phone: "12", password: "" }));

    expect(state.fieldErrors?.phone).toBeDefined();
    expect(state.fieldErrors?.password).toBeDefined();
    expect(mocks.signIn).not.toHaveBeenCalled();
  });
});

describe("logout", () => {
  beforeEach(() => vi.clearAllMocks());

  it("revokes the refresh token and clears the login even when Spring fails", async () => {
    mocks.readRefreshToken.mockResolvedValue("refresh");
    mocks.signOut.mockRejectedValue(new TypeError("fetch failed"));
    vi.spyOn(console, "error").mockImplementation(() => {});

    await expect(logout("/login")).rejects.toThrow("redirect:/login");

    expect(mocks.signOut).toHaveBeenCalledWith("refresh");
    expect(mocks.clearLogin).toHaveBeenCalled();
  });
});

describe("endSessionAfterPasswordChange", () => {
  beforeEach(() => vi.clearAllMocks());

  it("forgets the revoked login and asks to sign in again, back to the same page", async () => {
    await expect(
      endSessionAfterPasswordChange("/admin/settings?tab=password")
    ).rejects.toThrow(
      `redirect:/login?next=${encodeURIComponent("/admin/settings?tab=password")}`
    );

    expect(mocks.clearLogin).toHaveBeenCalled();
    expect(mocks.signOut).not.toHaveBeenCalled();
  });

  it("never sends the user to another site", async () => {
    await expect(
      endSessionAfterPasswordChange("//evil.example")
    ).rejects.toThrow("redirect:/login");
  });
});
