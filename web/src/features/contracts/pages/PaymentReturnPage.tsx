"use client";

import { useEffect, useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { ROUTES } from "@/constants/routes";
import { PAYMENT_STATUS } from "@/constants/statuses";
import { getOnlinePaymentRequest } from "@/lib/api/payments";
import type { components } from "@/lib/api/schema";
import { refreshRemote } from "@/lib/remote/sync";
import { formatMoney } from "@/lib/format";

export function PaymentReturnPage() {
  const [payment, setPayment] = useState<
    components["schemas"]["OnlinePaymentView"] | null
  >(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const requestId = new URLSearchParams(window.location.search).get(
      "requestId"
    );
    let ignore = false;
    let timer: ReturnType<typeof setTimeout>;
    async function check() {
      if (!requestId) {
        setError("Thiếu mã yêu cầu thanh toán. Vui lòng trở lại hợp đồng.");
        return;
      }
      try {
        const next = await getOnlinePaymentRequest(requestId);
        if (ignore) return;
        setPayment(next);
        setError(null);
        if (next.status === PAYMENT_STATUS.Succeeded) {
          await refreshRemote();
          return;
        }
        if (next.status === PAYMENT_STATUS.Pending)
          timer = setTimeout(check, 4000);
      } catch (failure) {
        console.error("Could not read returned payment status", failure);
        if (ignore) return;
        setError(
          "Không thể kiểm tra thanh toán. Vui lòng đăng nhập nếu phiên đã hết hạn; đừng thanh toán lại khi chưa kiểm tra hợp đồng."
        );
        timer = setTimeout(check, 4000);
      }
    }
    void check();
    return () => {
      ignore = true;
      clearTimeout(timer);
    };
  }, []);

  return (
    <div className="page">
      <section className="card l-stack" aria-live="polite">
        <h1 className="card-title">Thanh toán</h1>
        {error ? (
          <div role="alert">
            <Alert tone="error">{error}</Alert>
          </div>
        ) : null}
        {payment?.status === PAYMENT_STATUS.Succeeded ? (
          <Alert tone="good">Đã nhận thanh toán</Alert>
        ) : payment?.status === PAYMENT_STATUS.Failed ? (
          <Alert tone="wait">
            Yêu cầu đã hết hạn. Nếu đã thanh toán, vui lòng kiểm tra hợp đồng
            trước khi thử lại.
          </Alert>
        ) : !error ? (
          <p>Đang chờ xác nhận từ cổng thanh toán. Trang sẽ tự cập nhật.</p>
        ) : null}
        {payment?.amount ? <p>{formatMoney(payment.amount)}</p> : null}
        <ButtonLink href={ROUTES.account}>Về tài khoản</ButtonLink>
      </section>
    </div>
  );
}
