"use client";

import { DownloadIcon } from "@/components/icons";
import { PageHeader } from "@/components/layout/workspace/PageHeader";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { ROUTES } from "@/constants/routes";
import { CONTRACT_STATUS } from "@/constants/statuses";
import { formatInstant, formatInstantDate } from "@/lib/backend/rules";
import { formatMoney } from "@/lib/format";

import { useContractView } from "../../lib/contractView";

export function ContractSummaryBar({ number }: { number: string }) {
  const { loaded, view } = useContractView(number);
  if (!view) {
    return (
      <PageHeader
        screen="contractDetail"
        title={
          loaded ? `Không tìm thấy hợp đồng ${number}` : `Hợp đồng ${number}`
        }
      />
    );
  }
  const net = view.paid - view.refunded;
  const share = view.value ? Math.min(1, net / view.value) : 0;
  const awaiting =
    view.contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit;

  return (
    <PageHeader
      screen="contractDetail"
      title={`Hợp đồng ${view.contract.number}`}
      meta={
        <div className="contract-head-meta">
          <span>
            {view.order?.customerName} · {view.order?.customerPhone} · Bữa đầu{" "}
            {view.meals[0] ? formatInstantDate(view.meals[0].startsAt) : ""}
          </span>
          <StatusBadge domain="contract" status={view.contract.status} />
          {awaiting ? (
            <span>
              Hạn ký và cọc {formatInstant(view.contract.depositDeadline)}
            </span>
          ) : null}
          <span className="contract-head-paid">
            Đã thu ròng <b>{formatMoney(net)}</b> / {formatMoney(view.value)}
          </span>
          <span className="contract-head-progress" aria-hidden="true">
            <span style={{ width: `${share * 100}%` }} />
          </span>
        </div>
      }
      aside={
        <ButtonLink
          href={ROUTES.contractDocument(view.contract.number)}
          target="_blank"
          variant="primary"
        >
          <DownloadIcon size={18} />
          Xuất hợp đồng
        </ButtonLink>
      }
    />
  );
}
