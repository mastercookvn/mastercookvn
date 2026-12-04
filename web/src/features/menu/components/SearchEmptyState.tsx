import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";

/** Nothing matched the customer's words: say so and offer to start over. */
export function SearchEmptyState({
  query,
  what,
  onClear,
}: {
  query: string;
  what: string;
  onClear: () => void;
}) {
  return (
    <EmptyState className="search-empty">
      <p>
        Không tìm thấy {what} nào khớp với <b>“{query.trim()}”</b>.
      </p>
      <p className="text-soft text-small">
        Thử từ ngắn hơn, hoặc gõ không dấu như “ga nuong”.
      </p>
      <Button size="sm" onClick={onClear}>
        Xóa tìm kiếm
      </Button>
    </EmptyState>
  );
}
