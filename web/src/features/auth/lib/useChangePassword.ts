"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { unstable_rethrow } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";

import { changePassword } from "@/lib/api/accounts";
import { forgetAccessToken } from "@/lib/api/client";
import {
  API_ERROR_CODE,
  apiErrorMessage,
  ApiError,
  applyFieldErrors,
} from "@/lib/api/error";
import { LIVE_VALIDATION_MODE } from "@/lib/validation";

import { endSessionAfterPasswordChange } from "../actions";
import { changePasswordSchema } from "../schemas";

/** The password already changed in Spring, so only the local sign-out is left to the user. */
const PASSWORD_CHANGED_SIGN_IN_AGAIN =
  "Đã đổi mật khẩu nhưng chưa đăng xuất được trên trình duyệt này. Bấm Đăng xuất rồi đăng nhập lại bằng mật khẩu mới.";

/** UC-TK-02 1a. Spring signs every device out afterwards, this one included, so the user signs in again. */
export function useChangePassword(returnTo: string) {
  const [submitError, setSubmitError] = useState<string | null>(null);
  const form = useForm({
    resolver: zodResolver(changePasswordSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: {
      currentPassword: "",
      newPassword: "",
      confirmPassword: "",
    },
  });

  const onSubmit = form.handleSubmit(
    async ({ currentPassword, newPassword }) => {
      setSubmitError(null);
      try {
        await changePassword({ currentPassword, newPassword });
      } catch (error) {
        if (
          error instanceof ApiError &&
          error.code === API_ERROR_CODE.CurrentPasswordMismatch
        ) {
          form.setError("currentPassword", {
            type: "server",
            message: error.message,
          });
          return;
        }
        if (
          error instanceof ApiError &&
          error.code === API_ERROR_CODE.PasswordPolicyViolation
        ) {
          form.setError("newPassword", {
            type: "server",
            message: error.message,
          });
          return;
        }
        if (!applyFieldErrors(error, form.setError)) {
          setSubmitError(apiErrorMessage(error));
        }
        return;
      }
      forgetAccessToken();
      try {
        await endSessionAfterPasswordChange(returnTo);
      } catch (error) {
        // Next rejects a redirecting Server Action with its redirect, which must reach the router.
        unstable_rethrow(error);
        console.error(
          "Ending the session after a password change failed",
          error
        );
        setSubmitError(PASSWORD_CHANGED_SIGN_IN_AGAIN);
      }
    }
  );

  return { form, onSubmit, submitError };
}
