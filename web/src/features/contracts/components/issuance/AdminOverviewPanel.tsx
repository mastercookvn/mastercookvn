"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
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
import { confirmContractByPaper } from "@/lib/remote/contracts";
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
  const now = useNow();
  const { state, view } = useContractView(number);
  const completed =
    view?.meals.filter((meal) => meal.status === MEAL_STATUS.Completed) ?? [];
  const reviews = usePagination(completed, PAGE_SIZE.ReviewCards);
  if (!view) return <EmptyState>Không tìm thấy hợp đồng.</EmptyState>;
  const { contract, confirmation } = view;
  const awaiting =
    contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit;

  return (
    <div className="l-grid l-grid-decision">
      <div className="l-stack">
        <PanelHeader title="Các bữa trong hợp đồng" count={view.meals.length} />
        <DataTable
          searchable={false}
          columns={[
            "Bữa",
            num("Bàn ăn"),
            num("Giá trị"),
            num("Đã thu"),
            "Trạng thái",
          ]}
          rows={view.meals.map((meal) => [
            <span key="name" className="cell-stack">
              {mealLabel(meal)}
              <small>
                {formatInstantTime(meal.startsAt)}–
                {formatInstantTime(meal.endsAt)} · {meal.address}
              </small>
            </span>,
            meal.servingTables,
            formatMoney(meal.price.total),
            formatMoney(mealPaid(state, meal.id)),
            <StatusBadge key="status" domain="meal" status={meal.status} />,
          ])}
        />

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
              ]}
              rows={view.cancellations.map(({ meal, cancellation }) => [
                mealLabel(meal),
                cancellation.reason === CANCELLATION_REASON.NoShow
                  ? "Khách vắng mặt"
                  : "Khách yêu cầu",
                formatInstant(cancellation.requestedAt),
                formatMoney(cancellation.refund),
                formatMoney(cancellation.retained),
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
            <div>
              <div className="l-grid l-grid-2 items-start">
                {reviews.pageItems.map((meal) => (
                  <ReviewForm
                    key={meal.id}
                    meal={meal}
                    review={
                      state.reviews.find(
                        (review) => review.mealId === meal.id
                      ) ?? null
                    }
                    onBehalf
                  />
                ))}
              </div>
              <Pagination {...reviews.pagination} label="Phân trang đánh giá" />
            </div>
          </>
        ) : null}
      </div>
      <div className="l-stack">
        <section className="card l-stack">
          <h2 className="card-title card-title-flush">Điều kiện hiệu lực</h2>
          <div className="check-row">
            <span className="cell-stack">
              Khách xác nhận
              {confirmation ? (
                <small>{formatInstant(confirmation.signedAt)}</small>
              ) : null}
            </span>
            {confirmation ? (
              <Badge tone="good">
                {confirmation.method === CONFIRMATION_METHOD.Online
                  ? "Online"
                  : "Ký giấy"}
              </Badge>
            ) : (
              <Badge tone="wait">Chưa xác nhận</Badge>
            )}
          </div>
          <div className="check-row">
            <span className="cell-stack">
              Cọc bắt buộc
              <small>{formatMoney(view.required)}</small>
            </span>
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
          {awaiting ? (
            <p className="text-small text-soft">
              Đủ cả hai điều kiện thì hợp đồng tự có hiệu lực, các bữa chuyển
              sang đã xác nhận. Quá hạn thì hợp đồng hết hạn và nhả giữ chỗ.
            </p>
          ) : null}
        </section>
        {awaiting && !confirmation ? (
          <PaperSignatureForm
            idPrefix="contract"
            title="Ghi nhận ký giấy tại quầy"
            defaultSigner={view.order?.customerName ?? ""}
            onSubmit={async ({ signerName, attachments }) => {
              const outcome = await confirmContractByPaper(
                contract.id,
                signerName,
                attachments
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
    </div>
  );
}
