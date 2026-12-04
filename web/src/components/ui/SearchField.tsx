"use client";

import { useRef } from "react";

import { CloseIcon, SearchIcon } from "@/components/icons";
import { cn } from "@/lib/utils";

/** Large search box for storefront catalogs, with a clear button and a live result count. */
export function SearchField({
  id,
  label,
  placeholder,
  value,
  summary,
  className,
  onChange,
}: {
  id: string;
  label: string;
  placeholder: string;
  value: string;
  /** Read out after each search, e.g. "Tìm thấy 3 món". */
  summary?: string;
  className?: string;
  onChange: (value: string) => void;
}) {
  const inputRef = useRef<HTMLInputElement>(null);
  return (
    <div className={cn("search-field", className)}>
      <label htmlFor={id} className="visually-hidden">
        {label}
      </label>
      <SearchIcon size={20} className="search-field-icon" />
      <input
        ref={inputRef}
        id={id}
        type="search"
        className="input"
        placeholder={placeholder}
        autoComplete="off"
        enterKeyHint="search"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        onKeyDown={(event) => {
          if (event.key === "Escape" && value) {
            event.preventDefault();
            onChange("");
          }
        }}
      />
      {value ? (
        <button
          type="button"
          className="search-field-clear"
          aria-label="Xóa tìm kiếm"
          onClick={() => {
            onChange("");
            inputRef.current?.focus();
          }}
        >
          <CloseIcon size={16} />
        </button>
      ) : null}
      <span className="search-field-summary" aria-live="polite">
        {value.trim() ? summary : null}
      </span>
    </div>
  );
}
