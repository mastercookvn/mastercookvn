import { Toast } from "@base-ui/react/toast";

import { ApiError, apiErrorMessage } from "@/lib/api/error";

/** Queue behind the top-right error cards; usable outside React. */
export const errorNoticeManager = Toast.createToastManager();

export function notifyError(message: string, area?: string) {
  errorNoticeManager.add({
    // The same failure reported by two layers stays one card.
    id: message,
    priority: "high",
    description: message,
    ...(area ? { title: `Lỗi ở mục ${area}` } : {}),
  });
}

export function notifyApiError(error: unknown) {
  notifyError(
    apiErrorMessage(error),
    error instanceof ApiError ? error.area : undefined
  );
}
