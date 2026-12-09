"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { newPasswordSchema } from "@/features/auth/schemas";
import { Alert } from "@/components/ui/Alert";
import { PasswordField } from "@/components/ui/PasswordField";
import { useToast } from "@/components/ui/Toast";
import { resetAccountPassword } from "@/lib/api/accounts";
import { apiErrorMessage, applyFieldErrors } from "@/lib/api/error";
import { LIVE_VALIDATION_MODE } from "@/lib/validation";

import type { AccountView } from "../../lib/useAccounts";

const resetSchema = z.object({ password: newPasswordSchema });

export function ResetPasswordForm({
  formId,
  account,
  onSaved,
}: {
  formId: string;
  account: AccountView;
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [submitError, setSubmitError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(resetSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: { password: "" },
  });

  return (
    <form
      id={formId}
      className="l-stack"
      noValidate
      onSubmit={handleSubmit(async (values) => {
        setSubmitError(null);
        try {
          await resetAccountPassword(account.id ?? "", {
            temporaryPassword: values.password,
          });
          showToast(
            `Đã đặt mật khẩu tạm cho ${account.displayName}. Báo nhân viên ngoài hệ thống.`
          );
          onSaved();
        } catch (error) {
          if (!applyFieldErrors(error, setError)) {
            setSubmitError(apiErrorMessage(error));
          }
        }
      })}
    >
      {submitError ? <Alert tone="error">{submitError}</Alert> : null}
      <p className="text-small text-soft">
        Mọi phiên đăng nhập hiện tại của {account.displayName} sẽ bị đăng xuất.
      </p>
      <PasswordField
        id="account-reset-password"
        label="Mật khẩu tạm mới"
        autoComplete="new-password"
        {...register("password")}
        error={errors.password?.message}
      />
    </form>
  );
}
