"use client";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { MoneyRow } from "@/components/ui/MoneyRow";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { useToast } from "@/components/ui/Toast";
import {
  ADDENDUM_STATUS,
  CONFIRMATION_METHOD,
  PAYMENT_PURPOSE,
} from "@/constants/statuses";
import { confirmAddendum } from "@/lib/backend/actions";
import { dispatch, useSession } from "@/lib/backend/client";
import { formatMoney } from "@/lib/format";

import { mealLabel, type ContractView } from "../../lib/contractView";
import { PaymentCheckout } from "../payment/PaymentCheckout";

import { BeforeAfterTable } from "./BeforeAfterTable";

/** UC-HD-05 steps 7–8 for the customer: agree online, then pay the extra deposit if any. */
export function AddendumConfirmationPanel({ view }: { view: ContractView }) {
  const showToast = useToast();
  const session = useSession();
  const open = view.addenda.filter(
    (addendum) =>
      addendum.status === ADDENDUM_STATUS.Pending ||
      addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit
  );
  if (!open.length) {
    return <EmptyState>Không có thay đổi nào cần bạn đồng ý.</EmptyState>;
  }

  return open.map((addendum) => {
    const meal = view.meals.find((item) => item.id === addendum.mealId);
    return (
      <div key={addendum.id} className="l-grid l-grid-2 items-start">
        <section className="card l-stack">
          <div className="l-between">
            <h3 className="card-title card-title-flush">
              Thay đổi {meal ? mealLabel(meal) : "bữa tiệc"}
            </h3>
            <StatusBadge domain="addendum" status={addendum.status} />
          </div>
          <BeforeAfterTable before={addendum.before} after={addendum.after} />
          <MoneyRow
            label="Chênh lệch"
            value={formatMoney(addendum.difference)}
          />
          {addendum.extraDeposit ? (
            <MoneyRow
              label="Cần cọc thêm"
              value={formatMoney(addendum.extraDeposit)}
              total
            />
          ) : null}
          <p className="text-small text-soft">
            Thay đổi được áp dụng sau khi bạn đồng ý và cọc thêm (nếu có). Muốn
            đổi thêm, hãy gọi cho chúng tôi.
          </p>
          {addendum.status === ADDENDUM_STATUS.Pending ? (
            <div className="l-row">
              <Button
                variant="primary"
                onClick={() => {
                  const outcome = dispatch(
                    confirmAddendum,
                    {
                      addendumId: addendum.id,
                      method: CONFIRMATION_METHOD.Online,
                      signerName:
                        session?.name ?? view.order?.customerName ?? "",
                      accountPhone: session?.phone ?? null,
                      attachments: [],
                    },
                    session?.name ?? "Khách hàng"
                  );
                  showToast(
                    outcome.ok ? "Đã đồng ý thay đổi" : outcome.errors[0],
                    outcome.ok ? "success" : "error"
                  );
                }}
              >
                Đồng ý thay đổi
              </Button>
            </div>
          ) : (
            <Alert tone="wait">
              Bạn đã đồng ý. Hãy cọc thêm để áp dụng thay đổi.
            </Alert>
          )}
        </section>
        {addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit ? (
          <PaymentCheckout
            contract={view.contract}
            purpose={PAYMENT_PURPOSE.ExtraDeposit}
            mealId={addendum.mealId}
            addendumId={addendum.id}
            options={[
              {
                value: "extra",
                label: "Cọc thêm",
                amount: addendum.extraDeposit,
              },
            ]}
          />
        ) : null}
      </div>
    );
  });
}
