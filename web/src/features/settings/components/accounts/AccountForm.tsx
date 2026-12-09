"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { Alert } from "@/components/ui/Alert";
import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { PasswordField } from "@/components/ui/PasswordField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { ALL_ROLES, ROLE, ROLE_LABEL } from "@/constants/roles";
import { createAccount } from "@/lib/api/accounts";
import { apiErrorMessage, applyFieldErrors } from "@/lib/api/error";
import {
  LIVE_VALIDATION_MODE,
  personNameSchema,
  phoneSchema,
} from "@/lib/validation";

import { newPasswordSchema } from "@/features/auth/schemas";

const accountSchema = z.object({
  phone: phoneSchema,
  name: personNameSchema,
  password: newPasswordSchema,
  roles: z.array(z.enum(ROLE)).min(1, "Chọn ít nhất một vai trò"),
});

type AccountFormValues = z.input<typeof accountSchema>;

export function AccountForm({
  formId,
  onSaved,
}: {
  formId: string;
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [submitError, setSubmitError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<AccountFormValues, unknown, z.output<typeof accountSchema>>({
    resolver: zodResolver(accountSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: { phone: "", name: "", password: "", roles: [] },
  });

  const save = handleSubmit(async (values) => {
    setSubmitError(null);
    try {
      await createAccount({
        phone: values.phone,
        displayName: values.name,
        temporaryPassword: values.password,
        roles: values.roles,
      });
      showToast("Đã tạo tài khoản. Báo mật khẩu tạm cho nhân viên.");
      onSaved();
    } catch (error) {
      if (!applyFieldErrors(error, setError)) {
        setSubmitError(apiErrorMessage(error));
      }
    }
  });

  return (
    <form id={formId} className="l-stack" noValidate onSubmit={save}>
      {submitError ? <Alert tone="error">{submitError}</Alert> : null}
      <TextField
        id="account-phone"
        label="Số điện thoại"
        type="tel"
        inputMode="tel"
        autoComplete="off"
        {...register("phone")}
        error={errors.phone?.message}
        hint="SĐT là tên đăng nhập và không đổi được sau này."
      />
      <TextField
        id="account-name"
        label="Họ tên"
        {...register("name")}
        error={errors.name?.message}
      />
      <PasswordField
        id="account-password"
        label="Mật khẩu tạm"
        autoComplete="new-password"
        {...register("password")}
        error={errors.password?.message}
        hint="Báo mật khẩu này cho nhân viên ngoài hệ thống."
      />
      <fieldset className="l-stack gap-1.5">
        <legend className="field-legend">Vai trò</legend>
        {ALL_ROLES.map((role) => (
          <CheckboxLabel key={role} value={role} {...register("roles")}>
            {ROLE_LABEL[role]}
          </CheckboxLabel>
        ))}
        {errors.roles ? (
          <p className="field-error" role="alert">
            {errors.roles.message}
          </p>
        ) : null}
      </fieldset>
    </form>
  );
}
