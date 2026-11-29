"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { PhotoGalleryField } from "@/components/ui/PhotoGalleryField";
import { SelectField } from "@/components/ui/SelectField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import {
  PAYMENT_METHOD,
  PAYMENT_METHOD_OPTIONS,
  type PaymentMethod,
} from "@/constants/payment";
import {
  ADDENDUM_STATUS,
  CONTRACT_STATUS,
  PAYMENT_PURPOSE,
  type PaymentPurpose,
} from "@/constants/statuses";
import { proposeAllocation, recordManualPayment } from "@/lib/backend/actions";
import { dispatch, nowInstant, useSession } from "@/lib/backend/client";
import { formatInstant, toInstant } from "@/lib/backend/rules";
import { formatMoney, formatNumber } from "@/lib/format";

import { mealLabel, useContractView } from "../../lib/contractView";

const parseAmount = (text: string) => Number(text.replace(/\D/g, "")) || 0;

type Due = {
  key: string;
  label: string;
  purpose: PaymentPurpose;
  amount: number;
  mealId: string | null;
  addendumId: string | null;
};

/** UC-HD-04: cash or a transfer outside the QR flow, with voucher, evidence and meal allocation. */
export function RecordPaymentForm({ number }: { number: string }) {
  const showToast = useToast();
  const session = useSession();
  const { state, view } = useContractView(number);
  const [dueKey, setDueKey] = useState("");
  const [amountText, setAmountText] = useState("");
  const [method, setMethod] = useState<PaymentMethod>(PAYMENT_METHOD.Cash);
  const [receivedAt, setReceivedAt] = useState(() =>
    formatInstant(nowInstant())
  );
  const [voucher, setVoucher] = useState("");
  const [evidence, setEvidence] = useState<string[]>([]);
  const [shares, setShares] = useState<Record<string, string>>({});

  if (!view) return null;
  const { contract } = view;

  const dues: Due[] = [
    ...(contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit &&
    view.required > view.paid
      ? [
          {
            key: "deposit",
            label: "Đặt cọc",
            purpose: PAYMENT_PURPOSE.Deposit,
            amount: view.required - view.paid,
            mealId: null,
            addendumId: null,
          },
        ]
      : []),
    ...view.addenda
      .filter(
        (addendum) => addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit
      )
      .map((addendum) => ({
        key: addendum.id,
        label: `Cọc thêm theo phụ lục ${addendum.number}`,
        purpose: PAYMENT_PURPOSE.ExtraDeposit,
        amount: addendum.extraDeposit,
        mealId: addendum.mealId,
        addendumId: addendum.id,
      })),
    ...view.settlements
      .filter((settlement) => !settlement.closed && settlement.balance > 0)
      .map((settlement) => ({
        key: settlement.meal.id,
        label: `Còn lại của ${mealLabel(settlement.meal)}`,
        purpose: PAYMENT_PURPOSE.Settlement,
        amount: settlement.balance,
        mealId: settlement.meal.id,
        addendumId: null,
      })),
  ];
  const due = dues.find((item) => item.key === dueKey) ?? dues[0];

  if (!due) {
    return (
      <>
        <PanelHeader title="Ghi nhận thu tiền" />
        <Alert tone="good">Hợp đồng không còn khoản nào cần thu.</Alert>
      </>
    );
  }

  const amount = amountText === "" ? due.amount : parseAmount(amountText);
  const proposal = proposeAllocation(
    state,
    contract,
    due.purpose,
    amount,
    due.mealId
  );
  const allocations = proposal.map((item) => ({
    mealId: item.mealId,
    amount:
      shares[item.mealId] === undefined
        ? item.amount
        : parseAmount(shares[item.mealId]),
  }));
  const allocated = allocations.reduce((sum, item) => sum + item.amount, 0);

  const record = () => {
    const [date, time] = receivedAt.trim().split(/\s+/);
    const occurredAt = date && time ? toInstant(date, time) : null;
    if (!occurredAt) {
      showToast("Ngày nhận theo dạng dd/MM/yyyy HH:mm", "error");
      return;
    }
    const outcome = dispatch(
      recordManualPayment,
      {
        contractId: contract.id,
        purpose: due.purpose,
        method,
        amount,
        occurredAt,
        voucher,
        evidence,
        allocations,
        addendumId: due.addendumId,
      },
      session?.name ?? "Kế toán"
    );
    if (!outcome.ok) {
      showToast(outcome.errors[0], "error");
      return;
    }
    showToast(`Đã ghi ${formatMoney(amount)}, chứng từ ${voucher.trim()}`);
    setAmountText("");
    setVoucher("");
    setEvidence([]);
    setShares({});
  };

  return (
    <>
      <PanelHeader title="Ghi nhận thu tiền" subtitle={contract.number} />
      <div className="l-grid l-grid-main">
        <section className="card l-stack">
          <SelectField
            id="payment-due"
            label="Khoản thu"
            options={dues.map((item) => ({
              value: item.key,
              label: `${item.label} · ${formatMoney(item.amount)}`,
            }))}
            value={due.key}
            onValueChange={(value) => {
              setDueKey(value);
              setAmountText("");
              setShares({});
            }}
          />
          <div className="l-grid l-grid-2">
            <TextField
              id="payment-amount"
              label="Số tiền thực nhận (đ)"
              inputMode="numeric"
              value={amountText === "" ? formatNumber(due.amount) : amountText}
              onChange={(event) => {
                setAmountText(formatNumber(parseAmount(event.target.value)));
                setShares({});
              }}
            />
            <SelectField
              id="payment-method"
              label="Phương thức"
              options={PAYMENT_METHOD_OPTIONS}
              value={method}
              onValueChange={(value) => setMethod(value as PaymentMethod)}
            />
            <TextField
              id="payment-received-at"
              label="Thời điểm nhận"
              hint="dd/MM/yyyy HH:mm"
              value={receivedAt}
              onChange={(event) => setReceivedAt(event.target.value)}
            />
            <TextField
              id="payment-voucher"
              label="Mã chứng từ"
              placeholder="Ví dụ: PT-0012"
              value={voucher}
              onChange={(event) => setVoucher(event.target.value)}
            />
          </div>
          <PhotoGalleryField
            id="payment-evidence"
            label="Ảnh chứng từ (nếu có)"
            photos={evidence}
            onChange={setEvidence}
            max={5}
          />
        </section>
        <aside className="card l-stack">
          <h3 className="card-title card-title-flush">Phân bổ theo bữa</h3>
          {proposal.map((item) => {
            const meal = view.meals.find((entry) => entry.id === item.mealId);
            return (
              <TextField
                key={item.mealId}
                id={`share-${item.mealId}`}
                label={meal ? mealLabel(meal) : "Bữa"}
                inputMode="numeric"
                value={
                  shares[item.mealId] === undefined
                    ? formatNumber(item.amount)
                    : shares[item.mealId]
                }
                onChange={(event) =>
                  setShares({
                    ...shares,
                    [item.mealId]: formatNumber(
                      parseAmount(event.target.value)
                    ),
                  })
                }
              />
            );
          })}
          {allocated !== amount ? (
            <p className="field-error">
              Tổng phân bổ {formatMoney(allocated)} phải bằng số tiền{" "}
              {formatMoney(amount)}.
            </p>
          ) : null}
          <Button
            variant="primary"
            disabled={allocated !== amount || amount <= 0}
            onClick={record}
          >
            Ghi nhận thu tiền
          </Button>
        </aside>
      </div>
    </>
  );
}
