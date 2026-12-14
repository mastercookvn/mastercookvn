"use client";

import Link from "next/link";
import { useEffect } from "react";

import { WarningIcon } from "@/components/icons";
import { ROUTES } from "@/constants/routes";
import { useLowEquipmentStock } from "@/features/equipment/lib/useEquipment";
import { RESOURCE_STATUS } from "@/hooks/useApiResource";

/** One line on the home page; details and load errors live on the equipment screen. */
export function StockAlertList() {
  const { state } = useLowEquipmentStock();
  const error =
    state.status === RESOURCE_STATUS.Failed ? state.error : undefined;

  useEffect(() => {
    if (error) console.error("Could not load the equipment stock alert", error);
  }, [error]);

  if (state.status !== RESOURCE_STATUS.Ready) return null;

  const lowStock = state.data;
  if (!lowStock.length) return null;

  return (
    <Link
      href={`${ROUTES.workspaceEquipment}?tab=purchase`}
      className="stock-alert"
    >
      <WarningIcon size={18} />
      <span>
        <b>{lowStock.length} dụng cụ dưới tồn tối thiểu</b>
        <small>{lowStock.map((item) => item.name).join(", ")}</small>
      </span>
    </Link>
  );
}
