"use client";

import { useWatch } from "react-hook-form";

import { CheckIcon, LockIcon, ShieldIcon } from "@/components/icons";
import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { PasswordField } from "@/components/ui/PasswordField";
import { ROUTES } from "@/constants/routes";
import { PASSWORD_MIN_LENGTH } from "@/features/auth/schemas";
import { useChangePassword } from "@/features/auth/lib/useChangePassword";

const STRENGTH_LABEL = ["Rất yếu", "Yếu", "Tạm được", "Khá", "Mạnh"];

export function ChangePasswordForm({
  name,
  phone,
  roles,
}: {
  name: string;
  phone: string;
  roles: string;
}) {
  const { form, onSubmit, submitError } = useChangePassword(
    `${ROUTES.workspaceSettings}?tab=password`
  );
  const {
    register,
    control,
    formState: { errors, isSubmitting },
  } = form;
  const next = useWatch({ control, name: "newPassword" });

  const digits = phone.replace(/\D/g, "");
  // Advice only: Spring enforces just the length policy, mirrored by newPasswordSchema.
  const tips = [
    {
      label: `Tối thiểu ${PASSWORD_MIN_LENGTH} ký tự`,
      met: [...next].length >= PASSWORD_MIN_LENGTH,
    },
    {
      label: "Có cả chữ và số",
      met: /[a-zA-Z]/.test(next) && /\d/.test(next),
    },
    {
      label: "Có chữ hoa hoặc ký tự đặc biệt",
      met: /[A-Z]/.test(next) || /[^a-zA-Z0-9]/.test(next),
    },
    {
      label: "Không chứa số điện thoại của bạn",
      met:
        next !== "" &&
        (digits === "" || !next.replace(/\D/g, "").includes(digits)),
    },
  ];
  const score = tips.filter((tip) => tip.met).length;

  return (
    <>
      <PanelHeader title="Mật khẩu và đăng nhập" />
      <div className="password-layout">
        <form className="card l-stack" noValidate onSubmit={onSubmit}>
          <h3 className="card-title card-title-flush with-icon">
            <LockIcon size={18} />
            Đổi mật khẩu
          </h3>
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
          <div className="password-strength" aria-live="polite">
            <div className="password-meter" data-score={score}>
              {[1, 2, 3, 4].map((level) => (
                <span key={level} className={score >= level ? "is-on" : ""} />
              ))}
            </div>
            <span>
              Độ mạnh: <b>{next ? STRENGTH_LABEL[score] : "Chưa nhập"}</b>
            </span>
          </div>
          <ul className="password-rules">
            {tips.map((tip) => (
              <li key={tip.label} className={tip.met ? "is-met" : ""}>
                <CheckIcon size={14} />
                {tip.label}
              </li>
            ))}
          </ul>
          <PasswordField
            id="password-confirm"
            label="Nhập lại mật khẩu mới"
            autoComplete="new-password"
            {...register("confirmPassword")}
            error={errors.confirmPassword?.message}
          />
          <p className="text-small text-soft">
            Sau khi đổi, mọi thiết bị kể cả trình duyệt này sẽ bị đăng xuất.
            Đăng nhập lại bằng mật khẩu mới.
          </p>
          <div className="form-actions">
            <Button variant="primary" type="submit" disabled={isSubmitting}>
              {isSubmitting ? "Đang đổi…" : "Đổi mật khẩu"}
            </Button>
          </div>
        </form>

        <aside className="card l-stack">
          <h3 className="card-title card-title-flush with-icon">
            <ShieldIcon size={18} />
            Tài khoản đăng nhập
          </h3>
          <dl className="account-facts">
            <div>
              <dt>Họ tên</dt>
              <dd>{name}</dd>
            </div>
            <div>
              <dt>Tên đăng nhập (SĐT)</dt>
              <dd>{phone}</dd>
            </div>
            <div>
              <dt>Vai trò</dt>
              <dd>{roles}</dd>
            </div>
            <div>
              <dt>Thiết bị đang đăng nhập</dt>
              <dd>Trình duyệt này</dd>
            </div>
          </dl>
          <p className="text-small text-soft">
            Mật khẩu tạm do quản lý cấp nên đổi ngay ở lần đăng nhập đầu. Không
            dùng chung mật khẩu với tài khoản khác.
          </p>
        </aside>
      </div>
    </>
  );
}
