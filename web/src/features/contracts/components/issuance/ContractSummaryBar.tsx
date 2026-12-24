"use client";

import { DownloadIcon } from "@/components/icons";
import { PageHeader } from "@/components/layout/workspace/PageHeader";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { ROUTES } from "@/constants/routes";
import { formatInstantDate } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import { useContractView } from "../../lib/contractView";

export function ContractSummaryBar({ number }: { number: string }) {
  const { loaded, view } = useContractView(number);
  if (!view) {
    return (
      <PageHeader
        title={
          loaded ? `Không tìm thấy hợp đồng ${number}` : `Hợp đồng ${number}`
        }
      />
    );
  }
  const net = view.paid - view.refunded;
  const share = view.value ? Math.min(1, net / view.value) : 0;

  return (
    <PageHeader
      title={`Hợp đồng ${view.contract.number}`}
      status={<StatusBadge domain="contract" status={view.contract.status} />}
      meta={
        <>
          <span>{view.order?.customerName}</span>
          <span>{view.order?.customerPhone}</span>
          {view.meals[0] ? (
            <span>Bữa đầu {formatInstantDate(view.meals[0].startsAt)}</span>
          ) : null}
          <span className="contract-head-paid">
            Đã thu ròng <b>{formatMoney(net)}</b> / {formatMoney(view.value)}
            <span className="contract-head-progress" aria-hidden="true">
              <span style={{ width: `${share * 100}%` }} />
            </span>
          </span>
        </>
      }
      aside={
        <ButtonLink
          href={ROUTES.contractDocument(view.contract.number)}
          target="_blank"
        >
          <DownloadIcon size={18} />
          Xuất hợp đồng
        </ButtonLink>
      }
    />
  );
}
