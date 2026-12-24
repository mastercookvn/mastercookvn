"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

import { WORKSPACE_SCREENS } from "@/constants/permissions";
import { ROUTES } from "@/constants/routes";

const SECTIONS: { href: string; label: string; detail?: string }[] = [
  {
    href: ROUTES.workspaceOrders,
    label: "Đơn đặt tiệc",
    detail: "Chi tiết đơn",
  },
  {
    href: ROUTES.workspaceContracts,
    label: "Hợp đồng",
    detail: "Chi tiết hợp đồng",
  },
  {
    href: ROUTES.workspaceMeals,
    label: "Vận hành bữa",
    detail: "Chi tiết bữa",
  },
  { href: ROUTES.workspaceStaff, label: "Nhân sự" },
  { href: ROUTES.workspaceIngredients, label: "Nguyên liệu" },
  { href: ROUTES.workspaceEquipment, label: "Dụng cụ" },
  { href: ROUTES.workspaceCatalog, label: "Thực đơn và dịch vụ" },
  { href: ROUTES.workspaceReports, label: "Báo cáo" },
  { href: ROUTES.workspaceSettings, label: "Cài đặt" },
];

/** Names the list page (its only heading); a record page links back to its list instead. */
export function WorkspaceBreadcrumb() {
  const pathname = usePathname();
  const section = SECTIONS.find(
    ({ href }) => pathname === href || pathname.startsWith(`${href}/`)
  );

  if (section?.detail && pathname !== section.href) {
    return (
      <>
        <Link href={section.href}>{section.label}</Link>
        <span aria-hidden="true">/</span>
        <span>{section.detail}</span>
      </>
    );
  }
  return (
    <h1 className="workspace-title">
      {section?.label ?? WORKSPACE_SCREENS.dashboard.title}
    </h1>
  );
}
