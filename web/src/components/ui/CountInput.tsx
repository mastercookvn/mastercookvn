"use client";

import { useState, type ComponentProps, type FocusEvent } from "react";

import { TextField } from "./TextField";

type CountProps = {
  value: number;
  /** Receives 0 while the box is empty. */
  onValueChange: (value: number) => void;
  /** Runs on leaving the box, for rules that must not fire on a half-typed number. */
  onCommit?: () => void;
};

/** Keeps what is being typed, so a cleared box stays empty instead of turning into 0. */
function useCountText({ value, onValueChange, onCommit }: CountProps) {
  const [typed, setTyped] = useState<string | null>(null);
  return {
    type: "text",
    inputMode: "numeric" as const,
    value: typed ?? String(value),
    onFocus: (event: FocusEvent<HTMLInputElement>) =>
      event.currentTarget.select(),
    onChange: (event: { target: { value: string } }) => {
      const digits = event.target.value
        .replace(/\D/g, "")
        .replace(/^0+(?=\d)/, "");
      setTyped(digits);
      onValueChange(Number(digits));
    },
    onBlur: () => {
      setTyped(null);
      onCommit?.();
    },
  };
}

type OwnedProps = "value" | "onChange" | "onBlur" | "onFocus" | "type";

/** Whole-number box for table cells. */
export function CountInput({
  value,
  onValueChange,
  onCommit,
  ...props
}: Omit<ComponentProps<"input">, OwnedProps> & CountProps) {
  const text = useCountText({ value, onValueChange, onCommit });
  return <input {...props} {...text} />;
}

/** Whole-number box with a label. */
export function CountField({
  value,
  onValueChange,
  onCommit,
  ...props
}: Omit<ComponentProps<typeof TextField>, OwnedProps> & CountProps) {
  const text = useCountText({ value, onValueChange, onCommit });
  return <TextField {...props} {...text} />;
}
