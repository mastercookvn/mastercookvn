"use client";

import { Autocomplete } from "@base-ui/react/autocomplete";
import { useEffect, useState } from "react";

import {
  PLACE_QUERY_MIN_LENGTH,
  fallbackPlaceSuggestions,
} from "@/lib/places";
import { cn } from "@/lib/utils";

import { Field, fieldMessageId, type FieldProps } from "./Field";

const SEARCH_DELAY_MS = 300;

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
  const [searchedQuery, setSearchedQuery] = useState("");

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
        const next = body.suggestions.length
          ? body.suggestions
          : fallbackPlaceSuggestions(query);
        setSuggestions(next);
        setSearchedQuery(query);
      } catch (cause) {
        if (controller.signal.aborted) return;
        console.error("Could not load address suggestions", cause);
        setSuggestions(fallbackPlaceSuggestions(query));
        setSearchedQuery(query);
      }
    }, SEARCH_DELAY_MS);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [typed]);

  const query = typed.trim();
  const activeQuery = query.length >= PLACE_QUERY_MIN_LENGTH;
  const loading = activeQuery && searchedQuery !== query;
  const items = activeQuery ? suggestions : [];
  const showEmptyNotice =
    activeQuery && !loading && items.length === 0;
  const showPopup = activeQuery && (items.length > 0 || loading || showEmptyNotice);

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
            {showPopup ? (
              <Autocomplete.Popup className="address-popup">
                {items.length ? (
                  <>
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
                    <p className="address-credit">
                      Gợi ý địa chỉ · Dữ liệu © OpenStreetMap
                    </p>
                  </>
                ) : (
                  <p className="address-status">
                    {loading
                      ? "Đang tìm gợi ý địa chỉ..."
                      : "Chưa thấy gợi ý phù hợp — bạn vẫn có thể nhập tay địa chỉ đầy đủ."}
                  </p>
                )}
              </Autocomplete.Popup>
            ) : null}
          </Autocomplete.Positioner>
        </Autocomplete.Portal>
      </Autocomplete.Root>
    </Field>
  );
}
