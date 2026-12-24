"use client";

import { useRouter } from "next/navigation";
import { useId, useState } from "react";

import { SearchIcon } from "@/components/icons";
import { useDemoState } from "@/lib/demoStore";

import { searchRecords } from "./recordSearch";

/** Jumps to an order or contract from any page by code, customer or phone. */
export function WorkspaceSearch() {
  const router = useRouter();
  const listId = useId();
  const [query, setQuery] = useState("");
  const [open, setOpen] = useState(false);
  const [highlight, setHighlight] = useState(0);
  const orders = useDemoState((state) => state.orders);
  const contracts = useDemoState((state) => state.contracts);

  const hits = searchRecords({ orders, contracts }, query);
  const expanded = open && hits.length > 0;

  const openHit = (href: string) => {
    setQuery("");
    setOpen(false);
    router.push(href);
  };

  return (
    <div className="workspace-search">
      <SearchIcon size={16} />
      <input
        type="search"
        role="combobox"
        className="input"
        autoComplete="off"
        spellCheck={false}
        placeholder="Tìm mã đơn, hợp đồng, tên hoặc SĐT khách"
        aria-label="Tìm đơn và hợp đồng"
        aria-autocomplete="list"
        aria-expanded={expanded}
        aria-controls={listId}
        aria-activedescendant={expanded ? `${listId}-${highlight}` : undefined}
        value={query}
        onFocus={() => setOpen(true)}
        onBlur={() => setOpen(false)}
        onChange={(event) => {
          setQuery(event.target.value);
          setHighlight(0);
          setOpen(true);
        }}
        onKeyDown={(event) => {
          if (event.nativeEvent.isComposing) return;
          if (event.key === "ArrowDown") {
            event.preventDefault();
            setOpen(true);
            setHighlight(Math.max(0, Math.min(highlight + 1, hits.length - 1)));
          } else if (event.key === "ArrowUp") {
            event.preventDefault();
            setHighlight(Math.max(highlight - 1, 0));
          } else if (event.key === "Enter" && expanded) {
            event.preventDefault();
            openHit(hits[highlight].href);
          } else if (event.key === "Escape") {
            setOpen(false);
          }
        }}
      />
      {expanded ? (
        <ul id={listId} role="listbox" className="workspace-search-results">
          {hits.map((hit, index) => (
            <li
              key={hit.href}
              id={`${listId}-${index}`}
              role="option"
              aria-selected={index === highlight}
              onMouseEnter={() => setHighlight(index)}
              onMouseDown={(event) => {
                event.preventDefault();
                openHit(hit.href);
              }}
            >
              <b>{hit.title}</b>
              <span>{hit.status}</span>
              <small>{hit.detail}</small>
            </li>
          ))}
        </ul>
      ) : null}
      {open && query.trim() !== "" && hits.length === 0 ? (
        <p className="workspace-search-results is-empty" role="status">
          Không có đơn hay hợp đồng nào khớp “{query.trim()}”.
        </p>
      ) : null}
    </div>
  );
}
