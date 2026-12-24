import "server-only";

import { z } from "zod";

import { readApiResponse, sendApiRequest, type ApiRequest } from "./client";
import { API_ERROR_CODE, ApiError } from "./error";

/** Read per request so one build serves any deployment. Null when unset or not a URL. */
export function apiPublicUrl(): string | null {
  const parsed = z.url().safeParse(process.env.API_PUBLIC_URL);
  return parsed.success ? parsed.data : null;
}

/** Calls Spring from the Next.js server, where CORS does not apply. */
export async function serverApiRequest<Result>(
  request: ApiRequest,
  bearerToken: string | null = null
): Promise<Result> {
  const parsed = z
    .url()
    .safeParse(process.env.API_INTERNAL_URL ?? process.env.API_PUBLIC_URL);
  const baseUrl = parsed.success ? parsed.data : null;
  if (!baseUrl) {
    throw new ApiError(503, {
      status: 503,
      code: API_ERROR_CODE.ApiUrlMissing,
      detail: "Chưa cấu hình địa chỉ máy chủ. Vui lòng liên hệ quản trị.",
    });
  }
  return readApiResponse<Result>(
    await sendApiRequest(baseUrl, request, bearerToken)
  );
}
