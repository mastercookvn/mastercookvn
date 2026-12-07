"use client";

import Link from "next/link";

import { LockIcon, PhoneIcon, PinIcon } from "@/components/icons";
import { Logo } from "@/components/brand/Logo";
import { ROUTES } from "@/constants/routes";
import { MENU_TAB, SITE_ANCHOR, SITE_LINK } from "@/constants/siteAnchors";

import { siteConfig } from "@/config/site";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { useToday } from "@/hooks/useToday";

const ICON_SIZE = 17;

const FOOTER_GROUPS = [
  {
    id: "footer-explore",
    title: "Khám phá",
    links: [
      { href: ROUTES.home, label: "Trang chủ" },
      { href: `${ROUTES.menu}?tab=${MENU_TAB.Dishes}`, label: "Món lẻ" },
      { href: `${ROUTES.menu}?tab=${MENU_TAB.Sets}`, label: "Set thực đơn" },
      { href: ROUTES.services, label: "Dịch vụ" },
      { href: ROUTES.booking, label: "Đặt tiệc" },
    ],
  },
  {
    id: "footer-policies",
    title: "Chính sách",
    links: [
      {
        href: SITE_LINK.policy(SITE_ANCHOR.policyDeposit),
        label: "Đặt cọc",
      },
      {
        href: SITE_LINK.policy(SITE_ANCHOR.policyChanges),
        label: "Đổi món, thêm bớt bàn",
      },
      {
        href: SITE_LINK.policy(SITE_ANCHOR.policyRefund),
        label: "Hoàn tiền khi hủy tiệc",
      },
      {
        href: SITE_LINK.policy(SITE_ANCHOR.policyEquipment),
        label: "Dụng cụ và bồi thường",
      },
      {
        href: SITE_LINK.policy(SITE_ANCHOR.policyDelivery),
        label: "Vận chuyển và đặt trước",
      },
    ],
  },
  {
    id: "footer-support",
    title: "Hỗ trợ khách hàng",
    links: [
      { href: ROUTES.lookup, label: "Tra cứu đơn" },
      { href: ROUTES.account, label: "Tài khoản của tôi" },
      {
        href: SITE_LINK.policy(SITE_ANCHOR.policyTables),
        label: "Cách tính bàn và lượt khách",
      },
      { href: ROUTES.login, label: "Đăng nhập" },
    ],
  },
];

const PHONE_HREF = `tel:${siteConfig.phone.replaceAll(" ", "")}`;

export function SiteFooter() {
  const settings = useBusinessSettings();
  const year = useToday()?.getFullYear();

  return (
    <footer className="footer">
      <div className="footer-inner">
        <div className="footer-main">
          <div className="footer-brand">
            <Link
              href={ROUTES.home}
              className="footer-logo"
              aria-label={`${siteConfig.name}, về trang chủ`}
            >
              <Logo tone="dark" size={34} />
            </Link>
            <p>
              Nấu sẵn tại bếp, mang đến và phục vụ tiệc tận nơi trong phạm vi{" "}
              {settings.referenceRadiusKm} km.
            </p>
            <ul className="footer-contact">
              <li>
                <PhoneIcon size={ICON_SIZE} />
                <span>
                  Điện thoại, Zalo:{" "}
                  <a href={PHONE_HREF} className="footer-link">
                    {siteConfig.phone}
                  </a>
                </span>
              </li>
              <li>
                <PinIcon size={ICON_SIZE} />
                <span>
                  Phục vụ trong bán kính {settings.referenceRadiusKm} km
                </span>
              </li>
            </ul>
            <Link href={ROUTES.booking} className="footer-cta">
              Đặt tiệc ngay
            </Link>
          </div>

          <nav className="footer-nav" aria-label="Liên kết cuối trang">
            {FOOTER_GROUPS.map((group) => (
              <div key={group.id} className="footer-group">
                <h2 className="footer-heading">{group.title}</h2>
                <ul>
                  {group.links.map((link) => (
                    <li key={link.href}>
                      <Link href={link.href} className="footer-link">
                        {link.label}
                      </Link>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </nav>
        </div>

        <div className="footer-bottom">
          <p>
            © {year ? `${year} ` : ""}
            {siteConfig.name}. Bảo lưu mọi quyền.
          </p>
          <Link
            href={`${ROUTES.login}?next=${ROUTES.workspace}`}
            className="footer-link footer-staff"
          >
            <LockIcon size={ICON_SIZE} />
            Đăng nhập trang quản lý
          </Link>
        </div>
      </div>
    </footer>
  );
}
