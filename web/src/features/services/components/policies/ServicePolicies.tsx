"use client";

import { Skeleton } from "@/components/ui/Skeleton";
import { useLoadedBusinessSettings } from "@/hooks/useBusinessSettings";

import { ChangePolicyCard } from "./ChangePolicyCard";
import { DeliveryPolicyNote } from "./DeliveryPolicyNote";
import { DepositPolicyCard } from "./DepositPolicyCard";
import { EquipmentPolicyCard } from "./EquipmentPolicyCard";
import { RefundPolicyTable } from "./RefundPolicyTable";
import { TableTermsNote } from "./TableTermsNote";

/** Service terms as the branch manager currently sets them (TS01–TS27). */
export function ServicePolicies() {
  const settings = useLoadedBusinessSettings();
  if (!settings) {
    return (
      <div className="l-stack" aria-busy="true">
        <Skeleton className="h-16" />
        <div className="l-grid l-grid-2">
          <Skeleton className="h-36" />
          <Skeleton className="h-36" />
        </div>
        <Skeleton className="h-56" />
      </div>
    );
  }
  return (
    <>
      <TableTermsNote settings={settings} />
      <div className="l-grid l-grid-2">
        <DepositPolicyCard settings={settings} />
        <ChangePolicyCard settings={settings} />
      </div>
      <div className="l-grid l-grid-main">
        <RefundPolicyTable settings={settings} />
        <EquipmentPolicyCard settings={settings} />
      </div>
      <DeliveryPolicyNote settings={settings} />
    </>
  );
}
