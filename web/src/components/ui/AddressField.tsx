"use client";

import { Autocomplete } from "@base-ui/react/autocomplete";
import { useEffect, useState } from "react";

import { PLACE_QUERY_MIN_LENGTH } from "@/lib/places";
import { cn } from "@/lib/utils";

import { Field, fieldMessageId, type FieldProps } from "./Field";

const SEARCH_DELAY_MS = 350;

/** Free-text address with map suggestions; typing stays valid when nothing matches. */
export function AddressField({
  id,
  label,
  hint,
  error,
  value,
  placeholder,
  onChange,
}: Omit<FieldProps, "children"> & {
  value: string;
  placeholder?: string;
  onChange: (address: string) => void;
}) {
  const [suggestions, setSuggestions] = useState<string[]>([]);
  const [typed, setTyped] = useState("");

  useEffect(() => {
    const query = typed.trim();
    if (query.length < PLACE_QUERY_MIN_LENGTH) return;
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      try {
        const response = await fetch(
          `/api/places?q=${encodeURIComponent(query)}`,
          { signal: controller.signal }
        );
        if (!response.ok) {
          throw new Error(`Suggestions answered ${response.status}`);
        }
        const body = (await response.json()) as { suggestions: string[] };
        setSuggestions(body.suggestions);
      } catch (cause) {
        if (controller.signal.aborted) return;
        console.error("Could not load address suggestions", cause);
        setSuggestions([]);
      }
    }, SEARCH_DELAY_MS);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [typed]);

  const items = typed.trim().length < PLACE_QUERY_MIN_LENGTH ? [] : suggestions;

  return (
    <Field id={id} label={label} hint={hint} error={error}>
      <Autocomplete.Root
        items={items}
        filter={null}
        value={value}
        onValueChange={(next, details) => {
          onChange(next);
          setTyped(details.reason === "item-press" ? "" : next);
        }}
      >
        <Autocomplete.Input
          id={id}
          className={cn("input", error ? "has-error" : null)}
          placeholder={placeholder}
          autoComplete="off"
          aria-invalid={error ? true : undefined}
          aria-describedby={error || hint ? fieldMessageId(id) : undefined}
        />
        <Autocomplete.Portal>
          <Autocomplete.Positioner
            className="address-positioner"
            sideOffset={4}
          >
            {items.length ? (
              <Autocomplete.Popup className="address-popup">
                <Autocomplete.List>
                  {(item: string) => (
                    <Autocomplete.Item
                      key={item}
                      value={item}
                      className="address-option"
                    >
                      {item}
                    </Autocomplete.Item>
                  )}
                </Autocomplete.List>
                <p className="address-credit">Dữ liệu © OpenStreetMap</p>
              </Autocomplete.Popup>
            ) : null}
          </Autocomplete.Positioner>
        </Autocomplete.Portal>
      </Autocomplete.Root>
    </Field>
  );
}
