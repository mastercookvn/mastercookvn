import { connection } from "next/server";

import { API_ERROR_CODE } from "@/lib/api/error";
import { apiPublicUrl } from "@/lib/api/server";

const NO_STORE = { "Cache-Control": "no-store" };

/** Browser-reachable Spring base URL, read per request so one build serves any deployment. */
export async function GET() {
  await connection();
  const apiBaseUrl = apiPublicUrl();
  if (!apiBaseUrl) {
    console.error("API_PUBLIC_URL is missing or is not a URL");
    return Response.json(
      {
        status: 503,
        code: API_ERROR_CODE.ApiUrlMissing,
        detail: "Chưa cấu hình địa chỉ máy chủ. Vui lòng liên hệ quản trị.",
      },
      { status: 503, headers: NO_STORE }
    );
  }
  return Response.json({ apiBaseUrl }, { headers: NO_STORE });
}
