"use client";

import { Alert } from "@/components/ui/Alert";
import { PAYMENT_PURPOSE } from "@/constants/statuses";
import { formatMoney } from "@/lib/format";
import type { Contract } from "@/models/contracts";
import {
  paymentIntentKey,
  updateDemoState,
  useDemoState,
} from "@/lib/demoStore";

import {
  MINIMUM_DEPOSIT_LABEL,
  minimumDeposit,
} from "@/features/contracts/lib/contractState";

import { AllocationPreview } from "./AllocationPreview";
import { PaymentCheckout, type PaymentOption } from "./PaymentCheckout";

export function PaymentPanel({ contract }: { contract: Contract }) {
  const paidAmount = useDemoState((state) => state.depositPaidAmount);
  const intent = useDemoState(
    (state) =>
      state.paymentIntents[
        paymentIntentKey(contract.number, PAYMENT_PURPOSE.Deposit)
      ]
  );
  const issued = useDemoState((state) => state.contractIssued);
  const deposit = minimumDeposit(contract);

  if (!issued) {
    return (
      <Alert tone="wait">
        Hợp đồng đang được chuẩn bị. Bạn có thể đặt cọc khi hợp đồng sẵn sàng.
      </Alert>
    );
  }

  if (paidAmount > 0) {
    return (
      <Alert tone="good">
        Đã nhận {formatMoney(paidAmount)}. Phần còn lại{" "}
        {formatMoney(contract.total - paidAmount)} bạn thanh toán sau mỗi bữa
        tiệc.
      </Alert>
    );
  }

  const options: PaymentOption[] = [
    {
      value: "minimum",
      label: MINIMUM_DEPOSIT_LABEL,
      amount: deposit,
      hint: "Mức cọc ít nhất để hợp đồng có hiệu lực.",
    },
    {
      value: "custom",
      label: "Trả nhiều hơn",
      amount: deposit,
      range: { min: deposit, max: contract.total },
      hint: "Phần trả thêm được trừ vào lần thanh toán cuối.",
    },
    {
      value: "full",
      label: "Trả toàn bộ",
      amount: contract.total,
      hint: "Nếu hủy bữa, phần trả thêm ngoài tiền cọc được hoàn đủ.",
    },
  ].filter((option) => option.value === "minimum" || deposit < contract.total);

  return (
    <div className="l-grid l-grid-2">
      <PaymentCheckout
        contractNumber={contract.number}
        purpose={PAYMENT_PURPOSE.Deposit}
        referencePrefix={`COC-${contract.number.slice(-4)}`}
        options={options}
        onPaid={(paid) =>
          updateDemoState({ depositPaid: true, depositPaidAmount: paid.amount })
        }
      />
      <section className="card l-stack">
        <h3 className="card-title card-title-flush">Chia theo từng bữa</h3>
        <AllocationPreview
          contract={contract}
          amount={intent?.amount ?? deposit}
        />
        <p className="text-small text-soft">
          Số tiền được chia theo giá trị của từng bữa.
        </p>
      </section>
    </div>
  );
}
