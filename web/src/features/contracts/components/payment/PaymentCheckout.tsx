"use client";

import Image from "next/image";
import { useEffect, useState } from "react";

import { QrIcon } from "@/components/icons";
import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";

import { PAYMENT_STATUS, type PaymentPurpose } from "@/constants/statuses";
import { useNow } from "@/hooks/useNow";
import { getOnlinePaymentRequest } from "@/lib/api/payments";
import type { components } from "@/lib/api/schema";
import { createPaymentQr } from "@/lib/remote/contracts";
import { refreshRemote } from "@/lib/remote/sync";
import type { Contract } from "@/lib/backend/types";
import { formatMoney, formatNumber } from "@/lib/format";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";

export type PaymentOption = {
  value: string;
  label: string;
  amount: number;
  hint?: string;
  /** The customer types any amount in this range instead of a fixed amount. */
  range?: { min: number; max: number };
};

type OnlinePaymentView = components["schemas"]["OnlinePaymentView"];

const STATUS_POLL_MS = 4_000;

const parseAmount = (text: string) => Number(text.replace(/\D/g, "")) || 0;

function formatRemaining(ms: number) {
  const totalSeconds = Math.max(0, Math.ceil(ms / 1000));
  return `${Math.floor(totalSeconds / 60)}:${String(totalSeconds % 60).padStart(2, "0")}`;
}

/** UC-HD-03: each QR is one pending transaction valid for TS07; success comes only from the service. */
export function PaymentCheckout({
  contract,
  purpose,
  options,
  mealId = null,
  addendumId = null,
  onAmountChange,
}: {
  contract: Contract;
  purpose: PaymentPurpose;
  options: PaymentOption[];
  mealId?: string | null;
  addendumId?: string | null;
  onAmountChange?: (amount: number) => void;
}) {
  const settings = useBusinessSettings();
  const showToast = useToast();
  const now = useNow();
  const [selected, setSelected] = useState(options[0]?.value ?? "");
  const [customText, setCustomText] = useState("");
  const [choosing, setChoosing] = useState(false);
  const [qr, setQr] = useState<OnlinePaymentView | null>(null);
  const requestId = qr?.requestId;
  const waiting = qr?.status === PAYMENT_STATUS.Pending;

  // Only the payment service can mark it paid, so ask until it does.
  useEffect(() => {
    if (!requestId || !waiting) return;
    const timer = window.setInterval(() => {
      getOnlinePaymentRequest(requestId).then(
        (next) => {
          setQr(next);
          if (next.status !== PAYMENT_STATUS.Succeeded) return;
          showToast("Đã nhận thanh toán");
          void refreshRemote();
        },
        (error: unknown) => {
          console.error("Could not read the payment status", error);
        }
      );
    }, STATUS_POLL_MS);
    return () => window.clearInterval(timer);
  }, [requestId, waiting, showToast]);

  const live =
    waiting && qr.expiresAt && now !== null && now < Date.parse(qr.expiresAt)
      ? qr
      : null;
  const expired = waiting && !live && now !== null;

  const chosen =
    options.find((option) => option.value === selected) ?? options[0];
  const amount = chosen
    ? chosen.range
      ? parseAmount(customText)
      : chosen.amount
    : 0;
  const previewAmount = live && !choosing ? (live.amount ?? 0) : amount;

  useEffect(() => {
    if (previewAmount > 0) onAmountChange?.(previewAmount);
  }, [onAmountChange, previewAmount]);

  if (!chosen) return null;
  const rangeError = !chosen.range
    ? null
    : amount < chosen.range.min
      ? `Tối thiểu ${formatMoney(chosen.range.min)}`
      : amount > chosen.range.max
        ? `Tối đa ${formatMoney(chosen.range.max)}`
        : null;

  const createQr = async (value: number) => {
    const outcome = await createPaymentQr(contract.id, {
      amount: value,
      mealId: mealId ?? undefined,
      addendumId: addendumId ?? undefined,
    });
    if (outcome.ok) setQr(outcome.value);
    else showToast(outcome.errors[0], "error");
    setChoosing(false);
  };

  if (live && !choosing) {
    return (
      <section className="card l-stack items-center text-center">
        <h3 className="card-title card-title-flush">Quét mã để thanh toán</h3>
        <div className="amount-lg">{formatMoney(live.amount ?? 0)}</div>
        {live.qrPayload ? (
          <Image
            src={live.qrPayload}
            alt="Mã VietQR chuyển khoản"
            width={260}
            height={260}
            unoptimized
          />
        ) : (
          <Alert tone="error" className="w-full text-left">
            Chưa tạo được mã QR. Vui lòng gọi cho chúng tôi để được hỗ trợ.
          </Alert>
        )}
        <span className="text-code">
          Nội dung chuyển khoản {live.providerReference}
        </span>
        <span className="text-small text-soft">
          Giữ nguyên số tiền và nội dung. Mã hết hạn sau{" "}
          <b className="countdown">
            {formatRemaining(Date.parse(live.expiresAt ?? "") - (now ?? 0))}
          </b>
          . Trang tự cập nhật khi chúng tôi nhận được tiền.
        </span>
        <div className="l-row justify-center">
          <Button onClick={() => setChoosing(true)}>Đổi số tiền</Button>
        </div>
      </section>
    );
  }

  return (
    <section className="card l-stack">
      <h3 className="card-title card-title-flush">
        {options.length > 1 ? "Chọn số tiền" : "Số tiền cần trả"}
      </h3>
      {expired && !choosing ? (
        <Alert tone="wait">
          Mã QR trước đã hết hạn sau {settings.qrValidityMinutes} phút. Nếu đã
          chuyển tiền theo mã đó, đừng chuyển lại, chúng tôi sẽ kiểm tra giúp
          bạn.
        </Alert>
      ) : null}
      <div className="pay-options" role="radiogroup">
        {options.map((option) => (
          <label key={option.value} className="pay-option">
            <input
              type="radio"
              name={`${contract.id}-${purpose}-${mealId ?? addendumId ?? ""}`}
              value={option.value}
              checked={option.value === chosen.value}
              onChange={() => setSelected(option.value)}
            />
            <b>{option.label}</b>
            <span className="price">
              {option.range ? "Tự nhập" : formatMoney(option.amount)}
            </span>
            {option.hint ? <small>{option.hint}</small> : null}
          </label>
        ))}
      </div>
      {chosen.range ? (
        <TextField
          id={`${contract.id}-${purpose}-amount`}
          label="Số tiền (đ)"
          inputMode="numeric"
          placeholder={formatNumber(chosen.range.min)}
          value={customText}
          onChange={(event) =>
            setCustomText(
              event.target.value === ""
                ? ""
                : formatNumber(parseAmount(event.target.value))
            )
          }
          error={customText === "" ? null : rangeError}
          hint={`Từ ${formatMoney(chosen.range.min)} đến ${formatMoney(chosen.range.max)}.`}
        />
      ) : null}
      <div className="l-row justify-end">
        <Button
          variant="primary"
          disabled={rangeError !== null || amount <= 0}
          onClick={() => createQr(amount)}
        >
          <QrIcon size={18} />
          {expired ? "Tạo mã QR mới" : "Thanh toán"}
        </Button>
      </div>
    </section>
  );
}
