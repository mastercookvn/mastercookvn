"use client";

import { Suspense } from "react";

import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { SearchField } from "@/components/ui/SearchField";
import { useSearchQuery } from "@/hooks/useSearchQuery";
import { useDemoState } from "@/lib/demoStore";
import { matchesSearch } from "@/lib/search";

import { ServiceCard } from "./ServiceCard";

function ServiceCatalog({
  query,
  onQueryChange,
}: {
  query: string;
  /** Absent while the address bar is not read yet. */
  onQueryChange?: (query: string) => void;
}) {
  const services = useDemoState((state) => state.services);
  const activeServices = services.filter((service) => service.active !== false);
  const matching = activeServices.filter((service) =>
    matchesSearch(query, [service.name, service.description, service.unit])
  );

  if (!activeServices.length) {
    return <EmptyState>Chưa có dịch vụ nào.</EmptyState>;
  }

  return (
    <section className="l-stack gap-4">
      <SearchField
        id="services-search"
        label="Tìm dịch vụ"
        placeholder="Tìm dịch vụ, ví dụ: trang trí, MC, âm thanh"
        value={query}
        summary={`Tìm thấy ${matching.length} dịch vụ`}
        onChange={(next) => onQueryChange?.(next)}
      />
      {matching.length ? (
        <div className="l-grid l-grid-4">
          {matching.map((service, index) => (
            <ServiceCard
              key={service.id}
              service={service}
              query={query}
              index={index}
            />
          ))}
        </div>
      ) : (
        <EmptyState className="search-empty">
          <p>
            Không tìm thấy dịch vụ nào khớp với <b>“{query.trim()}”</b>.
          </p>
          <p className="text-soft text-small">
            Chính sách đặt cọc, hoàn tiền và vận chuyển nằm ngay bên dưới.
          </p>
          <Button size="sm" onClick={() => onQueryChange?.("")}>
            Xóa tìm kiếm
          </Button>
        </EmptyState>
      )}
    </section>
  );
}

function SearchableServices() {
  const [query, setQuery] = useSearchQuery();
  return <ServiceCatalog query={query} onQueryChange={setQuery} />;
}

export function ServiceCardGrid() {
  return (
    <Suspense fallback={<ServiceCatalog query="" />}>
      <SearchableServices />
    </Suspense>
  );
}
