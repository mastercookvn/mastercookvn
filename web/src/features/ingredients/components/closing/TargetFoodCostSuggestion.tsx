"use client";

import { useCallback, useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { Dialog } from "@/components/ui/Dialog";
import { useToast } from "@/components/ui/Toast";
import { ROUTES } from "@/constants/routes";
import { RESOURCE_STATUS, useApiResource } from "@/hooks/useApiResource";
import { apiErrorMessage } from "@/lib/api/error";
import { getTargetFoodCostSuggestion } from "@/lib/api/inventory";
import { acceptFoodCostSuggestion } from "@/lib/api/settings";
import { formatRate } from "@/lib/format";
import { mutate, once } from "@/lib/remote/mutate";

import { formatMonth } from "../../lib/inventoryMonth";
import { isKnown } from "../../lib/useInventory";

/** UC-KHO-03 5a / UC-DM-07 2a: the manager takes the month's actual food cost as the target, or keeps the current one. */
export function TargetFoodCostSuggestion({ month }: { month: string }) {
  const showToast = useToast();
  const load = useCallback(() => getTargetFoodCostSuggestion(month), [month]);
  const { state, reload } = useApiResource(load);
  const [confirming, setConfirming] = useState(false);
  const [busy, setBusy] = useState(false);

  if (state.status === RESOURCE_STATUS.Loading) return null;
  if (state.status === RESOURCE_STATUS.Failed) {
    return <Alert tone="error">{apiErrorMessage(state.error)}</Alert>;
  }

  const { currentTargetFoodCost: current, suggestedTargetFoodCost: suggested } =
    state.data;
  const same = current === suggested;

  const accept = async () => {
    setBusy(true);
    const outcome = await mutate(() =>
      once("accept-food-cost", month, (key) =>
        acceptFoodCostSuggestion(month, key)
      )
    );
    setBusy(false);
    showToast(
      outcome.ok
        ? "Đã đổi food cost mục tiêu, áp dụng từ bây giờ"
        : outcome.errors[0],
      outcome.ok ? "success" : "error"
    );
    reload();
  };

  return (
    <section className="card target-food-cost">
      <div>
        <h3 className="card-title card-title-flush">Food cost mục tiêu</h3>
        <p className="text-small text-soft">
          {!isKnown(suggested)
            ? "Tháng này chưa có food cost thực tế nên giữ mục tiêu đang dùng."
            : same
              ? "Mục tiêu đang bằng food cost thực tế của tháng này."
              : "Đổi mục tiêu chỉ tính lại giá gợi ý; giá bán và hợp đồng giữ nguyên."}
        </p>
      </div>
      <dl className="target-food-cost-values">
        <div>
          <dt>Đang dùng</dt>
          <dd>{isKnown(current) ? formatRate(current) : "—"}</dd>
        </div>
        <div>
          <dt>Thực tế {formatMonth(month)}</dt>
          <dd>{isKnown(suggested) ? formatRate(suggested) : "—"}</dd>
        </div>
      </dl>
      <div className="l-row gap-2">
        <ButtonLink href={`${ROUTES.workspaceSettings}?tab=parameters`}>
          Nhập mức khác
        </ButtonLink>
        {isKnown(suggested) && !same ? (
          <Button
            variant="primary"
            disabled={busy}
            onClick={() => setConfirming(true)}
          >
            Dùng {formatRate(suggested)}
          </Button>
        ) : null}
      </div>
      {isKnown(suggested) ? (
        <Dialog
          open={confirming}
          onOpenChange={setConfirming}
          title={`Đổi food cost mục tiêu sang ${formatRate(suggested)}`}
          confirmLabel="Đổi mục tiêu"
          onConfirm={() => void accept()}
        >
          <p className="text-soft">
            Có hiệu lực ngay cho mọi món: giá gợi ý được tính lại theo mức mới.
            Giá bán đang dùng và hợp đồng đã chốt không đổi.
          </p>
        </Dialog>
      ) : null}
    </section>
  );
}
