"use client";

import { useState } from "react";

import { AddButton } from "@/components/ui/AddButton";
import { ApiResourceGate } from "@/components/ui/ApiResourceGate";
import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { Drawer } from "@/components/ui/Drawer";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { RowMenu } from "@/components/ui/RowMenu";
import { useToast } from "@/components/ui/Toast";
import { CUSTOMER_ROLE, ROLE, ROLE_LABEL } from "@/constants/roles";
import { setAccountLock } from "@/lib/api/accounts";
import { apiErrorMessage } from "@/lib/api/error";

import { useAccounts, type AccountView } from "../../lib/useAccounts";
import { AccountEditForm } from "./AccountEditForm";
import { AccountForm } from "./AccountForm";
import { ResetPasswordForm } from "./ResetPasswordForm";

const FORM_ID = "account-form";

const DRAWER_MODE = {
  Create: "create",
  Edit: "edit",
  ResetPassword: "reset-password",
} as const;

type DrawerState =
  | { mode: typeof DRAWER_MODE.Create }
  | { mode: typeof DRAWER_MODE.Edit; account: AccountView }
  | { mode: typeof DRAWER_MODE.ResetPassword; account: AccountView };

export function AccountTable() {
  const { state, reload } = useAccounts();

  return (
    <ApiResourceGate
      title="Tài khoản và phân quyền"
      state={state}
      onRetry={reload}
    >
      {(accounts) => <AccountPanel accounts={accounts} reload={reload} />}
    </ApiResourceGate>
  );
}

function AccountPanel({
  accounts,
  reload,
}: {
  accounts: AccountView[];
  reload: () => void;
}) {
  const showToast = useToast();
  const [drawer, setDrawer] = useState<DrawerState | null>(null);
  const isInternal = (account: AccountView) =>
    account.roles?.some((role) => role !== CUSTOMER_ROLE) ?? false;
  const internalAccounts = accounts.filter(isInternal);

  /** Spec: the last active branch manager can never lose access. */
  const isLastManager = (account: AccountView) =>
    !account.locked &&
    (account.roles?.includes(ROLE.BranchManager) ?? false) &&
    accounts.filter(
      (other) => !other.locked && other.roles?.includes(ROLE.BranchManager)
    ).length === 1;

  const toggleLock = async (account: AccountView) => {
    const locked = !account.locked;
    try {
      await setAccountLock(account.id ?? "", { locked });
      showToast(
        locked
          ? `Đã khóa ${account.displayName}, không đăng nhập được nữa`
          : `Đã mở khóa ${account.displayName}`
      );
      reload();
    } catch (error) {
      showToast(apiErrorMessage(error), "error");
    }
  };

  const closeDrawer = () => setDrawer(null);
  const saved = () => {
    closeDrawer();
    reload();
  };

  const drawerTitle = (current: DrawerState | null) => {
    if (current === null) return "";
    if (current.mode === DRAWER_MODE.Create) return "Thêm tài khoản nội bộ";
    const name = current.account.displayName;
    return current.mode === DRAWER_MODE.Edit
      ? `Sửa tài khoản: ${name}`
      : `Đặt lại mật khẩu: ${name}`;
  };

  return (
    <>
      <PanelHeader
        title="Tài khoản và phân quyền"
        count={internalAccounts.length}
        actions={
          <AddButton onClick={() => setDrawer({ mode: DRAWER_MODE.Create })}>
            Thêm tài khoản
          </AddButton>
        }
      />
      <DataTable
        label="Danh sách tài khoản nội bộ"
        searchPlaceholder="Tìm theo tên, SĐT, vai trò"
        columns={["Họ tên", "SĐT", "Vai trò", "Trạng thái", ""]}
        rowActions={internalAccounts.map((account) => ({
          onSelect: () => setDrawer({ mode: DRAWER_MODE.Edit, account }),
          selected:
            drawer !== null &&
            "account" in drawer &&
            drawer.account.id === account.id,
        }))}
        rows={internalAccounts.map((account) => [
          account.displayName ?? "",
          account.phone ?? "",
          <div key="roles" className="l-row gap-1">
            {(account.roles ?? []).map((role) => (
              <span key={role} className="role-chip">
                {ROLE_LABEL[role as keyof typeof ROLE_LABEL] ?? "Khách hàng"}
              </span>
            ))}
          </div>,
          account.locked ? (
            <Badge key="status" tone="error">
              Đã khóa
            </Badge>
          ) : (
            <Badge key="status" tone="good">
              Hoạt động
            </Badge>
          ),
          <RowMenu
            key="actions"
            label={`Thao tác với ${account.displayName}`}
            items={[
              {
                label: "Sửa tên, vai trò",
                onSelect: () => setDrawer({ mode: DRAWER_MODE.Edit, account }),
              },
              {
                label: "Đặt lại mật khẩu",
                onSelect: () =>
                  setDrawer({ mode: DRAWER_MODE.ResetPassword, account }),
              },
              {
                label: account.locked
                  ? "Mở khóa"
                  : isLastManager(account)
                    ? "Khóa (quản lý cuối cùng)"
                    : "Khóa tài khoản",
                disabled: isLastManager(account),
                onSelect: () => void toggleLock(account),
              },
            ]}
          />,
        ])}
      />
      <p className="text-small text-soft">
        Không thể gỡ vai trò Quản lý cơ sở hoặc khóa quản lý cuối cùng. Bảng chỉ
        liệt kê tài khoản nội bộ.
      </p>
      <Drawer
        open={drawer !== null}
        onOpenChange={(open) => {
          if (!open) closeDrawer();
        }}
        title={drawerTitle(drawer)}
        formId={FORM_ID}
        submitLabel={
          drawer?.mode === DRAWER_MODE.Create
            ? "Lưu tài khoản"
            : drawer?.mode === DRAWER_MODE.ResetPassword
              ? "Đặt mật khẩu"
              : "Lưu thay đổi"
        }
      >
        {drawer?.mode === DRAWER_MODE.Create ? (
          <AccountForm formId={FORM_ID} onSaved={saved} />
        ) : null}
        {drawer?.mode === DRAWER_MODE.Edit ? (
          <AccountEditForm
            key={drawer.account.id}
            formId={FORM_ID}
            account={drawer.account}
            accounts={accounts}
            onSaved={saved}
          />
        ) : null}
        {drawer?.mode === DRAWER_MODE.ResetPassword ? (
          <ResetPasswordForm
            key={drawer.account.id}
            formId={FORM_ID}
            account={drawer.account}
            onSaved={saved}
          />
        ) : null}
      </Drawer>
    </>
  );
}
