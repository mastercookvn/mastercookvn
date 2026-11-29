"use client";

import { Badge } from "@/components/ui/Badge";
import { DataTable } from "@/components/ui/DataTable";
import { EmptyState } from "@/components/ui/EmptyState";
import { PanelHeader } from "@/components/ui/PanelHeader";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { useToast } from "@/components/ui/Toast";
import { num } from "@/components/ui/tableColumns";
import {
  CANCELLATION_REASON,
  CONFIRMATION_METHOD,
  CONTRACT_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import { useNow } from "@/hooks/useNow";
import { confirmContract } from "@/lib/backend/actions";
import { dispatch, useSession } from "@/lib/backend/client";
import { formatInstant, formatInstantTime } from "@/lib/backend/rules";
import { mealPaid } from "@/lib/backend/selectors";
import { formatMoney } from "@/lib/format";

import { mealLabel, useContractView } from "../../lib/contractView";

import { ReviewForm } from "../review/ReviewForm";

import { PaperSignatureForm } from "./PaperSignatureForm";
import { TransactionTable } from "./TransactionTable";

/** UC-HD-01/02 overview for staff: meals, activation conditions, signature and money. */
export function AdminOverviewPanel({ number }: { number: string }) {
  const showToast = useToast();
  const session = useSession();
  const now = useNow();
  const { state, view } = useContractView(number);
  if (!view) return <EmptyState>Không tìm thấy hợp đồng.</EmptyState>;
  const { contract, confirmation } = view;
  const awaiting =
    contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit;
  const completed = view.meals.filter(
    (meal) => meal.status === MEAL_STATUS.Completed
  );

  return (
    <>
      <PanelHeader title="Các bữa trong hợp đồng" count={view.meals.length} />
      <DataTable
        searchable={false}
        columns={[
          "Bữa",
          "Giờ",
          num("Bàn ăn"),
          num("Giá trị"),
          num("Đã thu"),
          "Trạng thái",
        ]}
        rows={view.meals.map((meal) => [
          <span key="name">
            {mealLabel(meal)}
            <br />
            <small className="text-soft">{meal.address}</small>
          </span>,
          `${formatInstantTime(meal.startsAt)}–${formatInstantTime(meal.endsAt)}`,
          meal.servingTables,
          formatMoney(meal.price.total),
          formatMoney(mealPaid(state, meal.id)),
          <StatusBadge key="status" domain="meal" status={meal.status} />,
        ])}
      />

      <div className="l-grid l-grid-2 items-start">
        <section className="card l-stack">
          <h3 className="card-title card-title-flush">Điều kiện hiệu lực</h3>
          <div className="check-row">
            <span>Khách xác nhận</span>
            {confirmation ? (
              <Badge tone="good">
                {confirmation.method === CONFIRMATION_METHOD.Online
                  ? "Online"
                  : "Ký giấy"}{" "}
                · {formatInstant(confirmation.signedAt)}
              </Badge>
            ) : (
              <Badge tone="wait">Chưa xác nhận</Badge>
            )}
          </div>
          <div className="check-row">
            <span>Cọc bắt buộc {formatMoney(view.required)}</span>
            {view.paid >= view.required ? (
              <Badge tone="good">Đủ</Badge>
            ) : (
              <Badge tone="wait">Đã thu {formatMoney(view.paid)}</Badge>
            )}
          </div>
          {awaiting ? (
            <div className="check-row">
              <span>Hạn ký và cọc</span>
              <Badge tone="wait">
                {formatInstant(contract.depositDeadline)}
              </Badge>
            </div>
          ) : null}
          <p className="text-small text-soft">
            Đủ cả hai điều kiện thì hợp đồng tự có hiệu lực, các bữa chuyển sang
            đã xác nhận. Quá hạn thì hợp đồng hết hạn và nhả giữ chỗ.
          </p>
        </section>
        {awaiting && !confirmation ? (
          <PaperSignatureForm
            idPrefix="contract"
            title="Ghi nhận ký giấy tại quầy"
            defaultSigner={view.order?.customerName ?? ""}
            onSubmit={({ signerName, attachments }) => {
              const outcome = dispatch(
                confirmContract,
                {
                  contractId: contract.id,
                  method: CONFIRMATION_METHOD.Paper,
                  signerName,
                  accountPhone: null,
                  attachments,
                },
                session?.name ?? "Tư vấn"
              );
              showToast(
                outcome.ok ? "Đã lưu bản ký giấy" : outcome.errors[0],
                outcome.ok ? "success" : "error"
              );
              return outcome.ok;
            }}
          />
        ) : null}
      </div>

      <PanelHeader title="Giao dịch" count={view.transactions.length} />
      <TransactionTable
        transactions={view.transactions}
        meals={view.meals}
        now={now}
      />

      {view.cancellations.length ? (
        <>
          <PanelHeader title="Bữa đã hủy" count={view.cancellations.length} />
          <DataTable
            searchable={false}
            columns={[
              "Bữa",
              "Trường hợp",
              "Thời điểm yêu cầu",
              num("Được hoàn"),
              num("Không hoàn"),
              "Người ghi",
            ]}
            rows={view.cancellations.map(({ meal, cancellation }) => [
              mealLabel(meal),
              cancellation.reason === CANCELLATION_REASON.NoShow
                ? "Khách vắng mặt"
                : "Khách yêu cầu",
              formatInstant(cancellation.requestedAt),
              formatMoney(cancellation.refund),
              formatMoney(cancellation.retained),
              cancellation.recordedBy,
            ])}
          />
        </>
      ) : null}

      {completed.length ? (
        <>
          <PanelHeader
            title="Đánh giá sau tiệc"
            subtitle="Ghi lại khi khách góp ý qua điện thoại hoặc trực tiếp"
          />
          <div className="l-grid l-grid-2 items-start">
            {completed.map((meal) => (
              <ReviewForm
                key={meal.id}
                meal={meal}
                review={
                  state.reviews.find((review) => review.mealId === meal.id) ??
                  null
                }
                onBehalf
              />
            ))}
          </div>
        </>
      ) : null}
    </>
  );
}
