"use client";

import Link from "next/link";

import { LockIcon, PhoneIcon } from "@/components/icons";
import { Logo } from "@/components/brand/Logo";
import { ROUTES } from "@/constants/routes";

import { siteConfig } from "@/config/site";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";

export function SiteFooter() {
  const settings = useBusinessSettings();
  return (
    <footer className="footer">
      <div className="footer-inner">
        <div className="l-stack gap-1.5">
          <Logo tone="dark" size={34} />
          <span>
            Dịch vụ nấu tiệc, giao món và phục vụ tận nơi trong phạm vi{" "}
            {settings.referenceRadiusKm} km.
          </span>
        </div>
        <div className="l-stack gap-1">
          <b>Liên hệ</b>
          <span>
            <PhoneIcon size={17} /> Điện thoại, Zalo: {siteConfig.phone}
          </span>
        </div>
        <div className="l-stack gap-1">
          <b>Nhân viên</b>
          <Link
            href={`${ROUTES.login}?next=${ROUTES.workspace}`}
            className="underline"
          >
            <LockIcon size={17} /> Đăng nhập trang quản lý
          </Link>
        </div>
      </div>
    </footer>
  );
}
