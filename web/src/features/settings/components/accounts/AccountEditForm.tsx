"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import { Alert } from "@/components/ui/Alert";
import { CheckboxLabel } from "@/components/ui/CheckboxLabel";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { ALL_ROLES, CUSTOMER_ROLE, ROLE, ROLE_LABEL } from "@/constants/roles";
import { updateAccount } from "@/lib/api/accounts";
import { apiErrorMessage, applyFieldErrors } from "@/lib/api/error";
import { LIVE_VALIDATION_MODE, personNameSchema } from "@/lib/validation";

import type { AccountView } from "../../lib/useAccounts";

export function AccountEditForm({
  formId,
  account,
  accounts,
  onSaved,
}: {
  formId: string;
  account: AccountView;
  accounts: AccountView[];
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [submitError, setSubmitError] = useState<string | null>(null);
  const isLastManager =
    !account.locked &&
    (account.roles?.includes(ROLE.BranchManager) ?? false) &&
    !accounts.some(
      (other) =>
        other.id !== account.id &&
        !other.locked &&
        other.roles?.includes(ROLE.BranchManager)
    );
  const keptCustomerRole = account.roles?.includes(CUSTOMER_ROLE) ?? false;
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(
      z.object({
        name: personNameSchema,
        roles: z
          .array(z.enum(ROLE))
          .min(1, "Chọn ít nhất một vai trò")
          .refine(
            (roles) => !isLastManager || roles.includes(ROLE.BranchManager),
            "Không gỡ vai trò Quản lý cơ sở của quản lý cuối cùng"
          ),
      })
    ),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: {
      name: account.displayName ?? "",
      roles: (account.roles ?? []).filter((role) => role !== CUSTOMER_ROLE),
    },
  });

  return (
    <form
      id={formId}
      className="l-stack"
      noValidate
      onSubmit={handleSubmit(async (values) => {
        setSubmitError(null);
        try {
          await updateAccount(account.id ?? "", {
            displayName: values.name,
            phone: account.phone ?? "",
            roles: values.roles,
            staffId: account.staffId,
          });
          showToast(
            `Đã lưu tài khoản ${values.name}. Phiên đăng nhập cũ của họ bị thu hồi nếu vai trò đổi.`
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
      <TextField
        id="account-edit-phone"
        label="Số điện thoại"
        value={account.phone ?? ""}
        disabled
        hint="SĐT là tên đăng nhập, không đổi được."
      />
      <TextField
        id="account-edit-name"
        label="Họ tên"
        {...register("name")}
        error={errors.name?.message}
      />
      <fieldset className="l-stack gap-1.5">
        <legend className="field-legend">Vai trò</legend>
        {ALL_ROLES.map((role) => (
          <CheckboxLabel key={role} value={role} {...register("roles")}>
            {ROLE_LABEL[role]}
          </CheckboxLabel>
        ))}
        {keptCustomerRole ? (
          <p className="text-small text-soft">
            Tài khoản này đồng thời là khách hàng; vai trò khách hàng được giữ
            nguyên.
          </p>
        ) : null}
        {errors.roles ? (
          <p className="field-error" role="alert">
            {errors.roles.message}
          </p>
        ) : null}
      </fieldset>
    </form>
  );
}
