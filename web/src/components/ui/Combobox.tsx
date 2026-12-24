"use client";

import { Combobox as BaseCombobox } from "@base-ui/react/combobox";
import { useRef, useState } from "react";

import { CheckIcon, ChevronIcon } from "@/components/icons";
import { foldText, matchesSearch } from "@/lib/search";
import { cn } from "@/lib/utils";

export type ComboboxOption = { value: string; label: string; meta?: string };

export type ComboboxProps = {
  id?: string;
  options: readonly ComboboxOption[];
  value: string;
  onValueChange: (value: string) => void;
  placeholder?: string;
  emptyText: string;
  "aria-label": string;
  "aria-invalid"?: boolean;
  "aria-describedby"?: string;
};

/** Text box that suggests options while typing; its arrow opens the whole list. */
export function Combobox({
  id,
  options,
  value,
  onValueChange,
  placeholder,
  emptyText,
  "aria-label": ariaLabel,
  "aria-invalid": ariaInvalid,
  "aria-describedby": ariaDescribedBy,
}: ComboboxProps) {
  const [query, setQuery] = useState("");
  const highlighted = useRef<ComboboxOption | undefined>(undefined);
  const container =
    typeof document === "undefined"
      ? undefined
      : (document.querySelector<HTMLElement>("[data-surface]") ?? undefined);

  const startsWithQuery = (option: ComboboxOption) =>
    foldText(option.label).startsWith(foldText(query.trim()));
  const matches = options
    .filter((option) => matchesSearch(query, [option.label]))
    .sort((a, b) => Number(startsWithQuery(b)) - Number(startsWithQuery(a)));

  return (
    <BaseCombobox.Root
      items={options}
      filteredItems={matches}
      value={options.find((option) => option.value === value) ?? null}
      isItemEqualToValue={(option, selected) => option.value === selected.value}
      autoHighlight
      onValueChange={(option) => onValueChange(option?.value ?? "")}
      onInputValueChange={(_, details) => {
        if (details.reason !== "input-change") setQuery("");
      }}
      onItemHighlighted={(option) => {
        highlighted.current = option;
      }}
    >
      <BaseCombobox.InputGroup
        className={cn("combobox", ariaInvalid && "has-error")}
      >
        <BaseCombobox.Input
          id={id}
          className="combobox-input"
          placeholder={placeholder}
          autoComplete="off"
          aria-label={ariaLabel}
          aria-invalid={ariaInvalid}
          aria-describedby={ariaDescribedBy}
          // Base UI holds typed text back while a Vietnamese IME composes it.
          onInput={(event) => setQuery(event.currentTarget.value)}
          onKeyDown={(event) => {
            if (event.key === "Tab" && query && highlighted.current) {
              onValueChange(highlighted.current.value);
            }
            if (event.key === "Enter" && !highlighted.current) {
              event.preventDefault();
            }
          }}
        />
        <BaseCombobox.Trigger
          className="combobox-trigger"
          aria-label={`Mở danh sách: ${ariaLabel}`}
        >
          <ChevronIcon size={16} className="rotate-90" />
        </BaseCombobox.Trigger>
      </BaseCombobox.InputGroup>
      <BaseCombobox.Portal container={container}>
        <BaseCombobox.Positioner className="select-positioner" sideOffset={6}>
          <BaseCombobox.Popup className="select-popup combobox-popup">
            <BaseCombobox.Empty className="combobox-empty">
              {emptyText}
            </BaseCombobox.Empty>
            <BaseCombobox.List>
              {(option: ComboboxOption) => (
                <BaseCombobox.Item
                  key={option.value}
                  value={option}
                  className="select-item"
                >
                  <span className="combobox-option">
                    {option.label}
                    {option.meta ? <small>{option.meta}</small> : null}
                  </span>
                  <BaseCombobox.ItemIndicator className="select-check">
                    <CheckIcon size={15} />
                  </BaseCombobox.ItemIndicator>
                </BaseCombobox.Item>
              )}
            </BaseCombobox.List>
          </BaseCombobox.Popup>
        </BaseCombobox.Positioner>
      </BaseCombobox.Portal>
    </BaseCombobox.Root>
  );
}
