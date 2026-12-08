"use client";

import { Dialog as BaseDialog } from "@base-ui/react/dialog";
import { useState } from "react";

import { CloseIcon } from "@/components/icons";
import { BUSINESS_RULES } from "@/constants/settings";
import { formatMoney } from "@/lib/format";

import type { StorefrontMenuSet } from "@/features/menu/lib/storefrontCatalog";

import { ChooseSetButton } from "./ChooseSetButton";
import { MenuSetDishList, type DishCourse } from "./MenuSetDishList";

/** The whole card opens it; the trigger's hit area is stretched over the card in CSS. */
export function MenuSetDetailsDialog({
  set,
  courses,
}: {
  set: StorefrontMenuSet;
  courses: readonly DishCourse[];
}) {
  const [open, setOpen] = useState(false);
  const container =
    typeof document === "undefined"
      ? undefined
      : (document.querySelector<HTMLElement>("[data-surface]") ?? undefined);

  return (
    <BaseDialog.Root open={open} onOpenChange={setOpen}>
      <BaseDialog.Trigger className="btn btn-text set-card-open">
        Xem {set.dishes.length} món
      </BaseDialog.Trigger>
      <BaseDialog.Portal container={container}>
        <BaseDialog.Backdrop className="dialog-backdrop" />
        <BaseDialog.Popup className="dialog dialog-set">
          <header className="dialog-set-head">
            <div className="l-stack gap-1">
              <BaseDialog.Title className="dialog-title">
                {set.name}
              </BaseDialog.Title>
              <BaseDialog.Description className="text-small text-soft">
                {formatMoney(set.price)} / bàn{" "}
                {BUSINESS_RULES.guestsPerStandardTable} người ·{" "}
                {set.dishes.length} món
              </BaseDialog.Description>
            </div>
            <BaseDialog.Close className="dialog-close" aria-label="Đóng">
              <CloseIcon size={18} />
            </BaseDialog.Close>
          </header>
          <div className="dialog-set-body">
            {set.description ? (
              <p className="text-small text-soft">{set.description}</p>
            ) : null}
            <MenuSetDishList courses={courses} />
          </div>
          <footer className="dialog-set-foot">
            <BaseDialog.Close className="btn">Đóng</BaseDialog.Close>
            <ChooseSetButton setId={set.id} />
          </footer>
        </BaseDialog.Popup>
      </BaseDialog.Portal>
    </BaseDialog.Root>
  );
}
