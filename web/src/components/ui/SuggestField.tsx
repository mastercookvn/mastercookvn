"use client";

import { Autocomplete } from "@base-ui/react/autocomplete";
import { useState } from "react";

import { ChevronIcon } from "@/components/icons";
import { useSurface } from "@/components/layout/Surface";
import { matchesSearch } from "@/lib/search";
import { cn } from "@/lib/utils";

import { Field, fieldMessageId, type FieldProps } from "./Field";

/** Free text with suggestions; `Combobox` is for picking an existing record. */
export function SuggestField({
  id,
  label,
  hint,
  error,
  value,
  onValueChange,
  onBlur,
  suggestions,
  placeholder,
}: Omit<FieldProps, "children" | "label"> & {
  label: string;
  value: string;
  onValueChange: (value: string) => void;
  onBlur?: () => void;
  suggestions: readonly string[];
  placeholder?: string;
}) {
  const [query, setQuery] = useState("");
  const container = useSurface();
  const matches = suggestions.filter((item) => matchesSearch(query, [item]));

  return (
    <Field id={id} label={label} hint={hint} error={error}>
      <Autocomplete.Root
        items={suggestions}
        filteredItems={matches}
        value={value}
        onValueChange={(next, details) => {
          onValueChange(next);
          if (details.reason !== "input-change") setQuery("");
        }}
      >
        <Autocomplete.InputGroup
          className={cn("combobox", error && "has-error")}
        >
          <Autocomplete.Input
            id={id}
            className="combobox-input"
            placeholder={placeholder}
            autoComplete="off"
            aria-invalid={error ? true : undefined}
            aria-describedby={error || hint ? fieldMessageId(id) : undefined}
            // Base UI holds typed text back while a Vietnamese IME composes it.
            onInput={(event) => setQuery(event.currentTarget.value)}
            onBlur={onBlur}
          />
          <Autocomplete.Trigger
            className="combobox-trigger"
            aria-label={`Mở danh sách: ${label}`}
          >
            <ChevronIcon size={16} className="rotate-90" />
          </Autocomplete.Trigger>
        </Autocomplete.InputGroup>
        <Autocomplete.Portal container={container}>
          <Autocomplete.Positioner className="select-positioner" sideOffset={6}>
            <Autocomplete.Popup className="select-popup">
              <Autocomplete.Empty className="combobox-empty">
                Lưu đúng đơn vị bạn vừa gõ.
              </Autocomplete.Empty>
              <Autocomplete.List>
                {(item: string) => (
                  <Autocomplete.Item
                    key={item}
                    value={item}
                    className="select-item"
                  >
                    {item}
                  </Autocomplete.Item>
                )}
              </Autocomplete.List>
            </Autocomplete.Popup>
          </Autocomplete.Positioner>
        </Autocomplete.Portal>
      </Autocomplete.Root>
    </Field>
  );
}
