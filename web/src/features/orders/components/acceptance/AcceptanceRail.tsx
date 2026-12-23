"use client";

import { useState } from "react";

import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { ROUTES } from "@/constants/routes";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { ORDER_STATUS } from "@/constants/statuses";
import { formatMoney } from "@/lib/format";

import { useAcceptanceChecks } from "@/features/orders/lib/acceptance";
import {
  useWorkspaceOrder,
  type WorkspaceOrder,
} from "@/features/orders/lib/useOrders";

import { AcceptanceCondition } from "./AcceptanceCondition";
import { AcceptOrderDialog } from "./AcceptOrderDialog";
import { RejectOrderDialog } from "./RejectOrderDialog";

function Rail({ order }: { order: WorkspaceOrder }) {
  const settings = useBusinessSettings();
  const checks = useAcceptanceChecks(order);
  const [acceptOpen, setAcceptOpen] = useState(false);
  const [rejectOpen, setRejectOpen] = useState(false);
  const allSurveyed = checks.surveyed === checks.mealCount;
  const canAccept =
    allSurveyed &&
    checks.checked &&
    !checks.equipmentShort &&
    !checks.staffShort;

  return (
    <aside className="card l-stack gap-2">
      <h3 className="card-title card-title-flush">Quyết định nhận đơn</h3>
      <AcceptanceCondition
        label="Khảo sát"
        ok={allSurveyed}
        note={`${checks.surveyed}/${checks.mealCount} bữa`}
      />
      <AcceptanceCondition
        label="Dụng cụ"
        ok={!checks.equipmentShort}
        note={
          !checks.checked
            ? "Chưa kiểm tra"
            : checks.equipmentShort
              ? "Thiếu"
              : "Đủ"
        }
      />
      <AcceptanceCondition
        label="Nhân sự"
        ok={!checks.staffShort}
        note={
          !checks.checked ? "Chưa kiểm tra" : checks.staffShort ? "Thiếu" : "Đủ"
        }
      />
      <div className="check-row">
        <span>Khoảng cách xa nhất</span>
        <Badge tone="neutral">
          {checks.farthest} km · tham khảo {settings.referenceRadiusKm} km
        </Badge>
      </div>
      <MoneyRow label="Tổng đơn" value={formatMoney(order.total)} total />
      {order.status === ORDER_STATUS.Pending ? (
        <>
          <Button
            variant="primary"
            disabled={!canAccept}
            onClick={() => setAcceptOpen(true)}
          >
            Nhận đơn, giữ chỗ {settings.temporaryHoldHours} giờ
          </Button>
          <Button variant="danger" onClick={() => setRejectOpen(true)}>
            Từ chối đơn
          </Button>
          <p className="text-small text-soft">
            Nhận toàn đơn, không nhận một phần. Cần trao đổi thêm thì giữ đơn ở
            trạng thái chờ.
          </p>
        </>
      ) : null}
      {order.contract ? (
        <ButtonLink
          href={ROUTES.workspaceContract(order.contract.number)}
          variant="primary"
        >
          Mở hợp đồng {order.contract.number}
        </ButtonLink>
      ) : null}
      <AcceptOrderDialog
        order={order}
        open={acceptOpen}
        onOpenChange={setAcceptOpen}
      />
      <RejectOrderDialog
        order={order}
        open={rejectOpen}
        onOpenChange={setRejectOpen}
      />
    </aside>
  );
}

export function AcceptanceRail({ code }: { code: string }) {
  const order = useWorkspaceOrder(code);
  return order ? <Rail order={order} /> : null;
}
