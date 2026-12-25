import type { FieldValues, Path, UseFormSetError } from "react-hook-form";

import {
  errorArea,
  fieldLabel,
  readableDetail,
  validationMessage,
} from "./errorText";
import type { components } from "./schema";

export type ApiProblem = components["schemas"]["ApiProblem"];

export type Violation = components["schemas"]["Violation"];

export const API_ERROR_CODE = {
  NotImplemented: "NOT_IMPLEMENTED",
  Unauthenticated: "UNAUTHENTICATED",
  Forbidden: "FORBIDDEN",
  InvalidCredentials: "INVALID_CREDENTIALS",
  InvalidRefreshToken: "INVALID_REFRESH_TOKEN",
  InvalidPhone: "INVALID_PHONE",
  PasswordPolicyViolation: "PASSWORD_POLICY_VIOLATION",
  CurrentPasswordMismatch: "CURRENT_PASSWORD_MISMATCH",
  ApiUrlMissing: "API_URL_MISSING",
} as const;

const FALLBACK_MESSAGE = "Có lỗi xảy ra. Vui lòng thử lại.";

const NETWORK_MESSAGE =
  "Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại.";

/** A failed backend call, carrying the RFC 9457 problem the server sent. */
export class ApiError extends Error {
  readonly status: number;

  readonly code: string | undefined;

  readonly violations: Violation[];

  readonly errorId: string | undefined;

  /** Screen the failed request belongs to, from its URL. */
  readonly area: string | undefined;

  constructor(status: number, problem: ApiProblem, url = "") {
    const detail = problem.detail ?? problem.title;
    super(detail ? readableDetail(status, detail) : FALLBACK_MESSAGE);
    this.name = "ApiError";
    this.status = status;
    this.code = problem.code;
    this.violations = problem.errors ?? [];
    this.errorId = problem.errorId;
    this.area = errorArea(url);
  }
}

export async function problemFrom(response: Response): Promise<ApiError> {
  const isJson = /json/.test(response.headers.get("Content-Type") ?? "");
  const problem: ApiProblem = isJson
    ? ((await response.json()) as ApiProblem)
    : { status: response.status, title: response.statusText };
  return new ApiError(response.status, problem, response.url);
}

/** Vietnamese message for any error thrown by an API call, one line per rejected field. */
export function apiErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    const lines = [
      error.message,
      ...error.violations.map(({ field, message = "" }) => {
        const problem = validationMessage(message);
        const label = field ? fieldLabel(field) : "";
        return `• ${label ? `${label}: ${problem}` : `Một mục ${problem}`}`;
      }),
    ];
    if (error.errorId) lines.push(`(Mã lỗi: ${error.errorId})`);
    return lines.join(error.violations.length ? "\n" : " ");
  }
  if (error instanceof TypeError) return NETWORK_MESSAGE;
  return FALLBACK_MESSAGE;
}

/** "meals[0].date" from Spring becomes "meals.0.date" for React Hook Form. */
const toFormPath = (field: string) => field.replace(/\[(\d+)\]/g, ".$1");

/** Puts server validation messages under their inputs. False when there were none. */
export function applyFieldErrors<Values extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<Values>
): boolean {
  if (!(error instanceof ApiError) || error.violations.length === 0) {
    return false;
  }
  for (const violation of error.violations) {
    if (!violation.field) continue;
    setError(toFormPath(violation.field) as Path<Values>, {
      type: "server",
      message: validationMessage(violation.message ?? ""),
    });
  }
  return true;
}
