"use client";

import Link from "next/link";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { ClockIcon, CoinIcon } from "@/components/icons";
import { Alert } from "@/components/ui/Alert";
import { buttonVariants } from "@/components/ui/buttonVariants";

import { useCustomerNotices } from "../../lib/useCustomerNotices";

export function CustomerNotices({ phone }: { phone: string }) {
  const notices = useCustomerNotices(phone);
  const { pageItems, pagination } = usePagination(notices, PAGE_SIZE.Notices);
  if (notices.length === 0) return null;

  return (
    <div aria-label="Thông báo" role="region">
      <div className="l-stack gap-2">
        {pageItems.map((notice) => (
          <Alert key={notice.id} tone={notice.tone} className="l-between">
            <span className="l-row flex-nowrap gap-2">
              {notice.tone === "wait" ? (
                <ClockIcon size={18} />
              ) : (
                <CoinIcon size={18} />
              )}
              <span>{notice.message}</span>
            </span>
            <Link
              href={notice.href}
              className={buttonVariants({ size: "sm", variant: "primary" })}
            >
              {notice.actionLabel}
            </Link>
          </Alert>
        ))}
      </div>
      <Pagination {...pagination} label="Phân trang thông báo" />
    </div>
  );
}
