"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useActionState } from "react";
import { useForm, useWatch } from "react-hook-form";

import { Alert } from "@/components/ui/Alert";
import { PasswordField } from "@/components/ui/PasswordField";
import { TextField } from "@/components/ui/TextField";
import { forgetAccessToken } from "@/lib/api/client";
import { LIVE_VALIDATION_MODE } from "@/lib/validation";

import { register } from "@/features/auth/actions";
import { PASSWORD_MIN_LENGTH, registerSchema } from "@/features/auth/schemas";

import { SubmitButton } from "./SubmitButton";

type RegisterField = "name" | "phone" | "password" | "confirmPassword";

export function RegisterForm() {
  const [state, action] = useActionState(register, {});
  const {
    register: field,
    control,
    trigger,
    getValues,
    formState: { errors: liveErrors },
  } = useForm({
    resolver: zodResolver(registerSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: { name: "", phone: "", password: "", confirmPassword: "" },
  });

  const values = useWatch({ control });

  // Controlled so the values survive React's form reset after a server error.
  const bind = (name: RegisterField) => ({
    ...field(name),
    value: values[name] ?? "",
    error: liveErrors[name]?.message ?? state.fieldErrors?.[name],
  });

  return (
    <form
      action={action}
      className="contents"
      noValidate
      onSubmit={(event) => {
        if (registerSchema.safeParse(getValues()).success) {
          forgetAccessToken();
          return;
        }
        event.preventDefault();
        void trigger();
      }}
    >
      <TextField
        id="register-name"
        label="Họ tên"
        autoComplete="name"
        placeholder="Nguyễn Thị Mai"
        {...bind("name")}
      />
      <TextField
        id="register-phone"
        label="Số điện thoại"
        type="tel"
        inputMode="tel"
        autoComplete="tel"
        placeholder="0903 123 456"
        hint="Dùng để đăng nhập."
        {...bind("phone")}
      />
      <PasswordField
        id="register-password"
        label="Mật khẩu"
        autoComplete="new-password"
        hint={`Ít nhất ${PASSWORD_MIN_LENGTH} ký tự.`}
        {...bind("password")}
      />
      <PasswordField
        id="register-confirm"
        label="Nhập lại mật khẩu"
        autoComplete="new-password"
        {...bind("confirmPassword")}
      />
      {state.error ? <Alert tone="error">{state.error}</Alert> : null}
      <SubmitButton>Tạo tài khoản</SubmitButton>
    </form>
  );
}
