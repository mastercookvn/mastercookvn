import { API_ERROR_CODE, ApiError, apiErrorMessage } from "@/lib/api/error";

import { Alert } from "./Alert";
import { Button } from "./Button";

/** Replaces a panel whose data could not load. */
export function ApiErrorState({
  error,
  onRetry,
}: {
  error: unknown;
  onRetry?: () => void;
}) {
  const notImplemented =
    error instanceof ApiError && error.code === API_ERROR_CODE.NotImplemented;
  return (
    <Alert tone={notImplemented ? "info" : "error"}>
      <p>{apiErrorMessage(error)}</p>
      {onRetry && !notImplemented ? (
        <Button variant="text" size="sm" onClick={onRetry}>
          Thử lại
        </Button>
      ) : null}
    </Alert>
  );
}
