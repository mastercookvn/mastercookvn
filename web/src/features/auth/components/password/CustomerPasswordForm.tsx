"use client";

import type { ReactNode } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { PasswordField } from "@/components/ui/PasswordField";
import { ROUTES } from "@/constants/routes";

import { useChangePassword } from "../../lib/useChangePassword";

const FORM_ID = "customer-password-form";

export function CustomerPasswordForm({ actions }: { actions: ReactNode }) {
  const { form, onSubmit, submitError } = useChangePassword(ROUTES.account);
  const {
    register,
    formState: { errors, isSubmitting },
  } = form;

  return (
    <>
      <form id={FORM_ID} className="l-stack" noValidate onSubmit={onSubmit}>
        {submitError ? <Alert tone="error">{submitError}</Alert> : null}
        <PasswordField
          id="password-current"
          label="Mật khẩu hiện tại"
          autoComplete="current-password"
          {...register("currentPassword")}
          error={errors.currentPassword?.message}
        />
        <PasswordField
          id="password-new"
          label="Mật khẩu mới"
          autoComplete="new-password"
          {...register("newPassword")}
          error={errors.newPassword?.message}
        />
        <PasswordField
          id="password-confirm"
          label="Nhập lại mật khẩu mới"
          autoComplete="new-password"
          hint="Sau khi đổi, bạn cần đăng nhập lại trên mọi thiết bị."
          {...register("confirmPassword")}
          error={errors.confirmPassword?.message}
        />
      </form>
      <div className="l-between">
        <Button
          variant="primary"
          type="submit"
          form={FORM_ID}
          disabled={isSubmitting}
        >
          {isSubmitting ? "Đang lưu…" : "Lưu mật khẩu"}
        </Button>
        {actions}
      </div>
    </>
  );
}
