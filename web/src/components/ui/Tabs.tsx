"use client";

import { Suspense, useId, type ReactNode } from "react";

import { useQueryParam } from "@/hooks/useQueryParam";

export type TabItem = { value: string; label: string };

type TabsProps = {
  items: TabItem[];
  panels: Record<string, ReactNode>;
  panelClassName?: string;
  header?: ReactNode;
  headerClassName?: string;
  param?: string;
};

function TabsView({
  items,
  panels,
  panelClassName = "tab-panel l-stack",
  header,
  headerClassName = "l-stack gap-2",
  active,
  onSelect,
}: TabsProps & { active: string; onSelect?: (value: string) => void }) {
  const id = useId();
  return (
    <>
      <div className={headerClassName}>
        {header}
        <div className="tabs" role="tablist">
          {items.map((item, index) => (
            <button
              key={item.value}
              id={`${id}-${item.value}`}
              type="button"
              role="tab"
              className="tab"
              tabIndex={item.value === active ? 0 : -1}
              aria-selected={item.value === active}
              onClick={() => onSelect?.(item.value)}
              onKeyDown={(event) => {
                let next: number;
                if (event.key === "ArrowRight")
                  next = (index + 1) % items.length;
                else if (event.key === "ArrowLeft")
                  next = (index - 1 + items.length) % items.length;
                else if (event.key === "Home") next = 0;
                else if (event.key === "End") next = items.length - 1;
                else return;
                event.preventDefault();
                event.currentTarget.parentElement
                  ?.querySelectorAll<HTMLButtonElement>('[role="tab"]')
                  [next]?.focus();
              }}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>
      <div
        key={active}
        role="tabpanel"
        aria-labelledby={`${id}-${active}`}
        tabIndex={0}
        className={panelClassName}
      >
        {panels[active]}
      </div>
    </>
  );
}

function TabsFromUrl(props: TabsProps) {
  const [value, setValue] = useQueryParam(props.param ?? "tab");
  const active = props.items.some((item) => item.value === value)
    ? (value as string)
    : props.items[0].value;

  return <TabsView {...props} active={active} onSelect={setValue} />;
}

export function Tabs({ param = "tab", ...props }: TabsProps) {
  if (!props.items.length) return null;
  return (
    <Suspense
      fallback={
        <TabsView {...props} param={param} active={props.items[0].value} />
      }
    >
      <TabsFromUrl {...props} param={param} />
    </Suspense>
  );
}
