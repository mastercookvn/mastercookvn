"use client";

import { Suspense } from "react";

import { usePagination } from "@/hooks/usePagination";
import { PAGE_SIZE } from "@/constants/pagination";
import { Pagination } from "@/components/ui/Pagination";
import { useSpotlightTarget } from "@/hooks/useSpotlightTarget";
import { SITE_ANCHOR } from "@/constants/siteAnchors";
import { ApiErrorState } from "@/components/ui/ApiErrorState";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { SearchField } from "@/components/ui/SearchField";
import { Skeleton } from "@/components/ui/Skeleton";
import { useSearchQuery } from "@/hooks/useSearchQuery";
import { matchesSearch } from "@/lib/search";

import {
  CATALOG_STATUS,
  useStorefrontCatalog,
  type StorefrontService,
} from "@/features/menu/lib/storefrontCatalog";

import { ServiceCard } from "./ServiceCard";

const LOADING_CARD_COUNT = 4;

function ServiceCatalog({
  services,
  query,
  onQueryChange,
}: {
  /** Serving services only, as Spring answers them. */
  services: StorefrontService[];
  query: string;
  /** Absent while the address bar is not read yet. */
  onQueryChange?: (query: string) => void;
}) {
  const matching = services.filter((service) =>
    matchesSearch(query, [service.name, service.description, service.unit])
  );

  const target = useSpotlightTarget();
  const { pageItems, pagination } = usePagination(
    matching,
    PAGE_SIZE.ServiceCards,
    {
      resetKey: query,
      focusIndex: matching.findIndex(
        (service) => SITE_ANCHOR.service(service.id) === target
      ),
    }
  );

  if (!services.length) {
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
        <div>
          <div className="l-grid l-grid-4">
            {pageItems.map((service, index) => (
              <ServiceCard
                key={service.id}
                service={service}
                query={query}
                index={index}
              />
            ))}
          </div>
          <Pagination {...pagination} label="Phân trang dịch vụ" />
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

function SearchableServices({ services }: { services: StorefrontService[] }) {
  const [query, setQuery] = useSearchQuery();
  return (
    <ServiceCatalog
      services={services}
      query={query}
      onQueryChange={setQuery}
    />
  );
}

export function ServiceCardGrid() {
  const state = useStorefrontCatalog();

  if (state.status === CATALOG_STATUS.Failed) {
    return <ApiErrorState error={state.error} onRetry={state.retry} />;
  }
  if (state.status === CATALOG_STATUS.Loading) {
    return (
      <div
        className="l-stack gap-4"
        role="status"
        aria-label="Đang tải dịch vụ"
      >
        <Skeleton className="h-12 w-2/5" />
        <div className="l-grid l-grid-4">
          {Array.from({ length: LOADING_CARD_COUNT }, (_, index) => (
            <Skeleton key={index} className="h-72 w-full" />
          ))}
        </div>
      </div>
    );
  }

  const { services } = state.catalog;
  return (
    <Suspense fallback={<ServiceCatalog services={services} query="" />}>
      <SearchableServices services={services} />
    </Suspense>
  );
}
