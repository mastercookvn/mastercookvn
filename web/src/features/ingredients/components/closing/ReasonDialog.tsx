"use client";

import { useState } from "react";

import { Dialog } from "@/components/ui/Dialog";
import { TextareaField } from "@/components/ui/TextareaField";

const REASON_MAX_LENGTH = 2000;

/** Returning a count and reopening a period both record a mandatory reason (UC-KHO-03 4a, 5b). */
export function ReasonDialog({
  id,
  open,
  onOpenChange,
  title,
  confirmLabel,
  description,
  onConfirm,
}: {
  id: string;
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: string;
  confirmLabel: string;
  description: string;
  onConfirm: (reason: string) => void;
}) {
  const [reason, setReason] = useState("");

  return (
    <Dialog
      open={open}
      onOpenChange={(next) => {
        if (!next) setReason("");
        onOpenChange(next);
      }}
      title={title}
      confirmLabel={confirmLabel}
      confirmDisabled={reason.trim() === ""}
      onConfirm={() => {
        onConfirm(reason.trim());
        setReason("");
      }}
    >
      <p className="text-soft">{description}</p>
      <TextareaField
        id={id}
        label="Lý do"
        rows={3}
        maxLength={REASON_MAX_LENGTH}
        value={reason}
        onChange={(event) => setReason(event.target.value)}
      />
    </Dialog>
  );
}
