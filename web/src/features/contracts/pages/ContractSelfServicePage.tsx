"use client";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { ClockIcon, DownloadIcon } from "@/components/icons";
import { Reveal } from "@/components/motion/Reveal";
import { Alert } from "@/components/ui/Alert";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusBadge } from "@/components/ui/StatusBadge";
import { Tabs } from "@/components/ui/Tabs";
import { ROUTES } from "@/constants/routes";
import {
  ADDENDUM_STATUS,
  CONTRACT_STATUS,
  MEAL_STATUS,
} from "@/constants/statuses";
import { useNow } from "@/hooks/useNow";
import { formatInstantDate } from "@/lib/backend/rules";

import { AddendumConfirmationPanel } from "../components/addendum/AddendumConfirmationPanel";
import { CancelMealsForm } from "../components/cancellation/CancelMealsForm";
import { CustomerOverview } from "../components/overview/CustomerOverview";
import { PaymentPanel } from "../components/payment/PaymentPanel";
import { ReviewForm } from "../components/review/ReviewForm";
import { CustomerBalancePanel } from "../components/settlement/CustomerBalancePanel";
import { useContractView } from "../lib/contractView";

const CANCELLABLE: readonly string[] = [
  MEAL_STATUS.Planned,
  MEAL_STATUS.Confirmed,
  MEAL_STATUS.Preparing,
];

function formatRemaining(ms: number) {
  const minutes = Math.max(0, Math.floor(ms / 60000));
  return `${Math.floor(minutes / 60)} giờ ${minutes % 60} phút`;
}

export function ContractSelfServicePage({ number }: { number: string }) {
  const { loaded, state, view } = useContractView(number);
  const now = useNow();
  const completed =
    view?.meals.filter((meal) => meal.status === MEAL_STATUS.Completed) ?? [];
  const reviews = usePagination(completed, PAGE_SIZE.ReviewCards);
  if (!view) {
    return (
      <div className="page">
        {loaded ? <EmptyState>Không tìm thấy hợp đồng.</EmptyState> : null}
      </div>
    );
  }
  const { contract } = view;
  const awaiting =
    contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit;
  const open = contract.status === CONTRACT_STATUS.Active || awaiting;
  const tabs = [
    { value: "overview", label: "Tổng quan" },
    ...(awaiting ? [{ value: "payment", label: "Đặt cọc" }] : []),
    ...(view.settlements.some(
      (settlement) =>
        !settlement.closed &&
        (settlement.meal.status === MEAL_STATUS.AwaitingSettlement ||
          settlement.balance < 0)
    )
      ? [{ value: "balance", label: "Thanh toán" }]
      : []),
    ...(view.addenda.some(
      (addendum) =>
        addendum.status === ADDENDUM_STATUS.Pending ||
        addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit
    )
      ? [{ value: "addendum", label: "Thay đổi" }]
      : []),
    ...(open && view.meals.some((meal) => CANCELLABLE.includes(meal.status))
      ? [{ value: "cancel", label: "Hủy bữa" }]
      : []),
    ...(completed.length ? [{ value: "review", label: "Đánh giá" }] : []),
  ];

  return (
    <div className="page">
      <div className="l-between">
        <div className="l-stack gap-1">
          <Reveal as="h1" variant="up" immediate className="h1-page">
            Hợp đồng tiệc
          </Reveal>
          <p className="l-row text-soft gap-2">
            {view.meals.length} bữa ·{" "}
            {view.meals
              .map((meal) => formatInstantDate(meal.startsAt))
              .join(", ")}
            <StatusBadge domain="contract" status={contract.status} />
          </p>
        </div>
        <ButtonLink
          href={ROUTES.contractDocument(contract.number)}
          target="_blank"
        >
          <DownloadIcon size={18} />
          Tải hợp đồng
        </ButtonLink>
      </div>
      {awaiting && now !== null ? (
        <Alert tone="wait">
          <ClockIcon size={18} />
          <span>
            Còn{" "}
            <span className="countdown">
              {formatRemaining(Date.parse(contract.depositDeadline) - now)}
            </span>{" "}
            để đồng ý và đặt cọc. Quá hạn, lịch tiệc bị hủy và tiền đã trả được
            hoàn lại.
          </span>
        </Alert>
      ) : null}
      {contract.status === CONTRACT_STATUS.Active ? (
        <Alert tone="good">
          Hợp đồng đã có hiệu lực. Lịch tiệc của bạn đã được giữ.
        </Alert>
      ) : null}
      <Tabs
        items={tabs}
        panelClassName="tab-panel page-stack"
        panels={{
          overview: <CustomerOverview view={view} />,
          payment: <PaymentPanel view={view} />,
          balance: <CustomerBalancePanel view={view} />,
          addendum: <AddendumConfirmationPanel view={view} />,
          cancel: <CancelMealsForm number={number} staff={false} />,
          review: (
            <div>
              <div className="l-stack gap-4">
                {reviews.pageItems.map((meal) => (
                  <ReviewForm
                    key={meal.id}
                    meal={meal}
                    review={
                      state.reviews.find(
                        (review) => review.mealId === meal.id
                      ) ?? null
                    }
                  />
                ))}
              </div>
              <Pagination {...reviews.pagination} label="Phân trang đánh giá" />
            </div>
          ),
        }}
      />
    </div>
  );
}
