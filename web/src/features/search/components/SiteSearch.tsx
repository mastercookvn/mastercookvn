"use client";

import { Dialog } from "@base-ui/react/dialog";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  useEffect,
  useId,
  useRef,
  useState,
  useSyncExternalStore,
  type CSSProperties,
  type MouseEvent,
  type ReactNode,
} from "react";

import {
  ArrowIcon,
  BookIcon,
  BowlIcon,
  ClocheIcon,
  FlagIcon,
  SearchIcon,
} from "@/components/icons";
import { HighlightText } from "@/components/ui/HighlightText";
import { MediaImage } from "@/components/ui/MediaImage";
import { useDemoState } from "@/lib/demoStore";
import { formatMoney } from "@/lib/format";
import { spotlight } from "@/lib/spotlight";

import {
  PAGE_ENTRIES,
  SEARCH_GROUP,
  SEARCH_GROUP_LABEL,
  searchSite,
  siteSearchEntries,
  type SearchEntry,
  type SearchGroup,
} from "@/features/search/lib/siteSearch";
import {
  CATALOG_STATUS,
  useStorefrontCatalog,
} from "@/features/menu/lib/storefrontCatalog";

const RESULTS_PER_GROUP = 4;

const GROUP_ICON: Record<SearchGroup, ReactNode> = {
  [SEARCH_GROUP.Dish]: <BowlIcon size={20} />,
  [SEARCH_GROUP.MenuSet]: <ClocheIcon size={20} />,
  [SEARCH_GROUP.Service]: <BookIcon size={20} />,
  [SEARCH_GROUP.Info]: <FlagIcon size={20} />,
};

type SearchOption = {
  key: string;
  href: string;
  anchor?: string;
  /** Position among all options, for the keyboard. */
  index: number;
  entry?: SearchEntry;
  /** The "see all" link that closes a group. */
  moreLabel?: string;
};

type ResultSection = {
  key: string;
  label: string;
  total?: number;
  options: SearchOption[];
};

const MORE_LABEL: Partial<Record<SearchGroup, (total: number) => string>> = {
  [SEARCH_GROUP.Dish]: (total) => `Xem cả ${total} món trong Thực đơn`,
  [SEARCH_GROUP.MenuSet]: (total) => `Xem cả ${total} set trong Thực đơn`,
  [SEARCH_GROUP.Service]: (total) => `Xem cả ${total} dịch vụ`,
};

const noSubscription = () => () => {};

/** "⌘K" on a Mac, "Ctrl K" elsewhere; null while rendering on the server. */
function useShortcutLabel() {
  return useSyncExternalStore(
    noSubscription,
    () => (/Mac|iPhone|iPad/.test(navigator.platform) ? "⌘K" : "Ctrl K"),
    () => null
  );
}

const isTyping = (target: EventTarget | null) =>
  target instanceof HTMLElement &&
  (target.isContentEditable ||
    ["INPUT", "TEXTAREA", "SELECT"].includes(target.tagName));

/** Storefront search over dishes, sets, services, pages and policies; each result opens where it lives. */
export function SiteSearch() {
  const router = useRouter();
  const listId = useId();
  const inputRef = useRef<HTMLInputElement>(null);
  // Leaving for a result hands focus to the page, not back to the trigger.
  const navigatingRef = useRef(false);
  const shortcutLabel = useShortcutLabel();

  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);

  // Every storefront page has the header: load the catalog once the search opens.
  const catalogState = useStorefrontCatalog({ enabled: open });
  const catalog =
    catalogState.status === CATALOG_STATUS.Ready
      ? catalogState.catalog
      : undefined;
  const services = useDemoState((state) => state.services);

  const searching = Boolean(query.trim());
  const groups = searching
    ? searchSite(
        siteSearchEntries({ catalog, services }),
        query,
        RESULTS_PER_GROUP
      )
    : [
        {
          group: null,
          entries: PAGE_ENTRIES,
          total: undefined,
          moreHref: undefined,
        },
      ];

  const options: SearchOption[] = [];
  const sections: ResultSection[] = groups.map((result) => {
    const sectionOptions = result.entries.map((entry, position) => ({
      key: entry.key,
      href: entry.href,
      anchor: entry.anchor,
      index: options.length + position,
      entry,
    }));
    options.push(...sectionOptions);
    const { group, moreHref } = result;
    const moreLabel = group ? MORE_LABEL[group] : undefined;
    if (moreHref && moreLabel && result.total !== undefined) {
      const more = {
        key: `${group}-more`,
        href: moreHref,
        index: options.length,
        moreLabel: moreLabel(result.total),
      };
      options.push(more);
      sectionOptions.push(more);
    }
    return {
      key: group ?? "pages",
      label: group ? SEARCH_GROUP_LABEL[group] : "Đi nhanh tới",
      total: result.total,
      options: sectionOptions,
    };
  });
  const active = Math.min(activeIndex, Math.max(options.length - 1, 0));
  const optionId = (index: number) => `${listId}-option-${index}`;

  useEffect(() => {
    const openOnShortcut = (event: KeyboardEvent) => {
      const commandK =
        (event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k";
      const slash = event.key === "/" && !isTyping(event.target);
      if (!commandK && !slash) return;
      event.preventDefault();
      setOpen(true);
    };
    window.addEventListener("keydown", openOnShortcut);
    return () => window.removeEventListener("keydown", openOnShortcut);
  }, []);

  useEffect(() => {
    if (!open) return;
    document
      .getElementById(optionId(active))
      ?.scrollIntoView({ block: "nearest" });
  });

  const go = (option: SearchOption) => {
    navigatingRef.current = true;
    setOpen(false);
    if (option.anchor) {
      // The spotlight scrolls once the card renders; Next would jump first.
      router.push(option.href, { scroll: false });
      spotlight(option.anchor);
    } else {
      router.push(option.href);
    }
  };

  // Ctrl/⌘-click and middle-click still open a new tab.
  const onOptionClick = (event: MouseEvent, option: SearchOption) => {
    if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
      return;
    }
    event.preventDefault();
    go(option);
  };

  const container =
    typeof document === "undefined"
      ? undefined
      : (document.querySelector<HTMLElement>("[data-surface]") ?? undefined);

  return (
    <Dialog.Root
      open={open}
      onOpenChange={(next) => {
        setOpen(next);
        if (next) {
          navigatingRef.current = false;
          setActiveIndex(0);
        }
      }}
    >
      <Dialog.Trigger
        className="site-search-trigger"
        aria-keyshortcuts="Meta+K Control+K /"
      >
        <SearchIcon size={17} />
        <span>Tìm kiếm</span>
        {shortcutLabel ? <kbd>{shortcutLabel}</kbd> : null}
      </Dialog.Trigger>
      <Dialog.Portal container={container}>
        <Dialog.Backdrop className="site-search-backdrop" />
        <Dialog.Popup
          className="site-search"
          initialFocus={inputRef}
          finalFocus={() => !navigatingRef.current}
          aria-label="Tìm kiếm"
        >
          <div className="site-search-bar">
            <SearchIcon size={20} className="site-search-bar-icon" />
            <input
              ref={inputRef}
              type="text"
              role="combobox"
              aria-label="Tìm món, set thực đơn, dịch vụ hoặc chính sách"
              aria-expanded={options.length > 0}
              aria-controls={listId}
              aria-autocomplete="list"
              aria-activedescendant={
                options.length ? optionId(active) : undefined
              }
              placeholder="Tìm món, set thực đơn, dịch vụ, chính sách…"
              autoComplete="off"
              spellCheck={false}
              enterKeyHint="go"
              value={query}
              onFocus={(event) => event.currentTarget.select()}
              onChange={(event) => {
                setQuery(event.target.value);
                setActiveIndex(0);
              }}
              onKeyDown={(event) => {
                if (
                  event.nativeEvent.isComposing ||
                  event.nativeEvent.keyCode === 229
                ) {
                  return;
                }
                if (!options.length) return;
                if (event.key === "ArrowDown" || event.key === "ArrowUp") {
                  event.preventDefault();
                  const step = event.key === "ArrowDown" ? 1 : -1;
                  setActiveIndex(
                    (active + step + options.length) % options.length
                  );
                }
                if (event.key === "Enter") {
                  event.preventDefault();
                  go(options[active]);
                }
              }}
            />
            <Dialog.Close className="site-search-esc">Esc</Dialog.Close>
          </div>

          <div
            id={listId}
            role="listbox"
            aria-label="Kết quả tìm kiếm"
            className="site-search-results"
          >
            {sections.map((section) => (
              <div
                key={section.key}
                role="group"
                aria-labelledby={`${listId}-${section.key}`}
                className="site-search-section"
              >
                <div
                  id={`${listId}-${section.key}`}
                  className="site-search-section-head"
                >
                  {section.label}
                  {section.total !== undefined ? (
                    <span>{section.total}</span>
                  ) : null}
                </div>
                {section.options.map((option) =>
                  option.entry ? (
                    <Link
                      key={option.key}
                      id={optionId(option.index)}
                      href={option.href}
                      role="option"
                      tabIndex={-1}
                      aria-selected={option.index === active}
                      className="site-search-option"
                      style={{ "--stagger": option.index } as CSSProperties}
                      onMouseMove={() => setActiveIndex(option.index)}
                      onClick={(event) => onOptionClick(event, option)}
                    >
                      <span className="site-search-thumb">
                        <MediaImage
                          imageKey={option.entry.imageKey}
                          src={option.entry.imageUrl}
                          alt=""
                          sizes="44px"
                          fallback={GROUP_ICON[option.entry.group]}
                        />
                      </span>
                      <span className="site-search-text">
                        <b>
                          <HighlightText
                            text={option.entry.title}
                            query={query}
                          />
                        </b>
                        <small>{option.entry.meta}</small>
                      </span>
                      {option.entry.price !== undefined ? (
                        <span className="site-search-price">
                          {formatMoney(option.entry.price)}
                          {option.entry.priceUnit ? (
                            <small> / {option.entry.priceUnit}</small>
                          ) : null}
                        </span>
                      ) : null}
                      <ArrowIcon size={16} className="site-search-go" />
                    </Link>
                  ) : (
                    <Link
                      key={option.key}
                      id={optionId(option.index)}
                      href={option.href}
                      role="option"
                      tabIndex={-1}
                      aria-selected={option.index === active}
                      className="site-search-more"
                      onMouseMove={() => setActiveIndex(option.index)}
                      onClick={(event) => onOptionClick(event, option)}
                    >
                      {option.moreLabel}
                      <ArrowIcon size={14} />
                    </Link>
                  )
                )}
              </div>
            ))}
            {searching && !options.length ? (
              <div className="site-search-empty" role="status">
                <b>Không tìm thấy “{query.trim()}”</b>
                <span>
                  Thử từ ngắn hơn hoặc gõ không dấu, ví dụ “lau thai”, “coc”,
                  “huy tiec”.
                </span>
              </div>
            ) : null}
          </div>

          <footer className="site-search-foot" aria-hidden="true">
            <span>
              <kbd>↑</kbd>
              <kbd>↓</kbd> chọn
            </span>
            <span>
              <kbd>Enter</kbd> mở
            </span>
            <span>
              <kbd>Esc</kbd> đóng
            </span>
          </footer>
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
