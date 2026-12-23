"use client";

import { Menu } from "@base-ui/react/menu";
import Link from "next/link";
import { useTransition, type ReactNode } from "react";

import { ChevronIcon, LogoutIcon, UserIcon } from "@/components/icons";
import { buttonVariants } from "@/components/ui/buttonVariants";
import { ROUTES } from "@/constants/routes";
import { forgetAccessToken } from "@/lib/api/client";
import { cn } from "@/lib/utils";

import { logout } from "@/features/auth/actions";

/** The signed-in name in the site header: opens the account page or signs out. */
export function SiteAccountMenu({
  name,
  accountHref,
  accountLabel,
  notice,
}: {
  name: string;
  accountHref: string;
  accountLabel: string;
  notice?: ReactNode;
}) {
  const [signingOut, startSignOut] = useTransition();
  const container =
    typeof document === "undefined"
      ? undefined
      : (document.querySelector<HTMLElement>("[data-surface]") ?? undefined);

  return (
    <Menu.Root>
      <Menu.Trigger className={cn(buttonVariants(), "nav-account")}>
        <UserIcon size={18} />
        <span className="nav-account-name">{name}</span>
        {notice}
        <ChevronIcon size={14} className="account-menu-chevron" />
      </Menu.Trigger>
      <Menu.Portal container={container}>
        <Menu.Positioner
          className="select-positioner"
          sideOffset={6}
          align="end"
        >
          <Menu.Popup className="select-popup account-menu-popup">
            <Menu.LinkItem
              className="select-item account-menu-item"
              closeOnClick
              render={<Link href={accountHref} />}
            >
              <UserIcon size={16} />
              {accountLabel}
            </Menu.LinkItem>
            <Menu.Item
              className="select-item account-menu-item"
              disabled={signingOut}
              onClick={() =>
                startSignOut(async () => {
                  forgetAccessToken();
                  await logout(ROUTES.home);
                })
              }
            >
              <LogoutIcon size={16} />
              {signingOut ? "Đang đăng xuất…" : "Đăng xuất"}
            </Menu.Item>
          </Menu.Popup>
        </Menu.Positioner>
      </Menu.Portal>
    </Menu.Root>
  );
}
