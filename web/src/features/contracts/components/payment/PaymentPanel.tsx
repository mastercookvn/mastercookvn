"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { BUSINESS_SETTINGS } from "@/constants/settings";
import { CONTRACT_STATUS, PAYMENT_PURPOSE } from "@/constants/statuses";
import { formatMoney } from "@/lib/format";

import type { ContractView } from "../../lib/contractView";

import { AllocationPreview } from "./AllocationPreview";
import { PaymentCheckout, type PaymentOption } from "./PaymentCheckout";

/** UC-HD-03 for the deposit: TS02 to TS03 of the contract, split by meal value. */
export function PaymentPanel({ view }: { view: ContractView }) {
  const { contract } = view;
  const due = Math.max(view.required - view.paid, 0);
  const remaining = Math.max(view.value - view.paid, 0);
  const [previewAmount, setPreviewAmount] = useState(due);

  if (contract.status !== CONTRACT_STATUS.AwaitingConfirmationAndDeposit) {
    return (
      <Alert tone="good">
        Đã nhận {formatMoney(view.paid)}. Phần còn lại bạn thanh toán sau mỗi
        bữa tiệc.
      </Alert>
    );
  }
  if (due === 0) {
    return (
      <Alert tone="good">
        Đã đủ tiền cọc ({formatMoney(view.paid)}). Hợp đồng có hiệu lực khi bạn
        đồng ý nội dung hợp đồng.
      </Alert>
    );
  }

  const options: PaymentOption[] = [
    {
      value: "minimum",
      label: `Cọc tối thiểu ${BUSINESS_SETTINGS.minimumDepositRate * 100}%`,
      amount: due,
      hint: "Mức cọc ít nhất để hợp đồng có hiệu lực.",
    },
    {
      value: "custom",
      label: "Trả nhiều hơn",
      amount: due,
      range: { min: due, max: remaining },
      hint: "Phần trả thêm được trừ vào lần thanh toán cuối.",
    },
    {
      value: "full",
      label: "Trả toàn bộ",
      amount: remaining,
      hint: "Nếu hủy bữa, phần trả thêm ngoài tiền cọc được hoàn đủ.",
    },
  ].filter((option) => option.value === "minimum" || due < remaining);

  return (
    <div className="l-grid l-grid-2">
      <PaymentCheckout
        contract={contract}
        purpose={PAYMENT_PURPOSE.Deposit}
        options={options}
        onAmountChange={setPreviewAmount}
      />
      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Chia theo từng bữa</h3>
        <AllocationPreview
          meals={view.liveMeals}
          amount={previewAmount || due}
        />
        <p className="text-small text-soft">
          Số tiền được chia theo giá trị của từng bữa.
        </p>
      </section>
    </div>
  );
}
