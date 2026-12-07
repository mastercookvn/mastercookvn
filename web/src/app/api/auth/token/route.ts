import { refreshTokens } from "@/lib/api/accountTokens";
import type { AccessTokenResponse } from "@/lib/api/client";
import { API_ERROR_CODE, ApiError } from "@/lib/api/error";
import { clearLogin, readRefreshToken, saveLogin } from "@/lib/auth";

const NO_STORE = { "Cache-Control": "no-store" };

const SIGNED_OUT = {
  status: 401,
  code: API_ERROR_CODE.Unauthenticated,
  detail: "Vui lòng đăng nhập.",
};

/**
 * Rotates the httpOnly refresh cookie and hands the browser a short-lived access
 * token for Spring. The browser client serialises calls across tabs (Web Locks),
 * because Spring revokes the whole token family when a refresh token is replayed.
 */
export async function POST() {
  const refreshToken = await readRefreshToken();
  if (!refreshToken) {
    return Response.json(SIGNED_OUT, { status: 401, headers: NO_STORE });
  }

  try {
    const tokens = await refreshTokens(refreshToken);
    if (!tokens.accessToken || !tokens.expiresIn) {
      throw new Error("Refresh answer is missing the access token");
    }
    await saveLogin(tokens);
    return Response.json(
      {
        accessToken: tokens.accessToken,
        expiresIn: tokens.expiresIn,
      } satisfies AccessTokenResponse,
      { headers: NO_STORE }
    );
  } catch (error) {
    if (
      error instanceof ApiError &&
      error.code === API_ERROR_CODE.InvalidRefreshToken
    ) {
      await clearLogin();
      return Response.json(SIGNED_OUT, { status: 401, headers: NO_STORE });
    }
    console.error("Refreshing the access token failed", error);
    const status = error instanceof ApiError ? error.status : 502;
    return Response.json(
      {
        status,
        code: error instanceof ApiError ? error.code : undefined,
        detail:
          error instanceof ApiError
            ? error.message
            : "Không kết nối được máy chủ. Vui lòng thử lại.",
      },
      { status, headers: NO_STORE }
    );
  }
}
