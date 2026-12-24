"use client";

import { useState } from "react";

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

const capacityResult = (checked: boolean, short: boolean) => {
  if (!checked) return { tone: "wait", note: "Chưa kiểm tra" } as const;
  return short
    ? ({ tone: "error", note: "Thiếu" } as const)
    : ({ tone: "good", note: "Đủ" } as const);
};

function Rail({ order }: { order: WorkspaceOrder }) {
  const settings = useBusinessSettings();
  const checks = useAcceptanceChecks(order);
  const [acceptOpen, setAcceptOpen] = useState(false);
  const [rejectOpen, setRejectOpen] = useState(false);
  const pending = order.status === ORDER_STATUS.Pending;
  const allSurveyed = checks.surveyed === checks.mealCount;
  const canAccept =
    allSurveyed &&
    checks.checked &&
    !checks.equipmentShort &&
    !checks.staffShort;

  return (
    <aside className="card l-stack gap-2">
      <h2 className="card-title card-title-flush">
        {pending ? "Quyết định nhận đơn" : "Tóm tắt đơn"}
      </h2>
      {pending ? (
        <>
          <AcceptanceCondition
            label="Khảo sát"
            tone={allSurveyed ? "good" : "wait"}
            note={`${checks.surveyed}/${checks.mealCount} bữa`}
          />
          <AcceptanceCondition
            label="Dụng cụ"
            {...capacityResult(checks.checked, checks.equipmentShort)}
          />
          <AcceptanceCondition
            label="Nhân sự"
            {...capacityResult(checks.checked, checks.staffShort)}
          />
        </>
      ) : null}
      <div className="check-row">
        <span>
          Khoảng cách xa nhất
          <br />
          <small className="text-soft">
            Tham khảo {settings.referenceRadiusKm} km
          </small>
        </span>
        <span className="tabular-nums">{checks.farthest} km</span>
      </div>
      <MoneyRow label="Tổng đơn" value={formatMoney(order.total)} total />
      {pending ? (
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
