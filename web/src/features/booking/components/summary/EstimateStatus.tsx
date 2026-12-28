import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";

export function EstimateStatus({
  loading,
  error,
  retry,
}: {
  loading: boolean;
  error: string | null;
  retry: () => void;
}) {
  if (error) {
    return (
      <Alert tone="error">
        <p>Không tạm tính được. {error}</p>
        <Button size="sm" variant="text" onClick={retry}>
          Thử lại
        </Button>
      </Alert>
    );
  }
  return loading ? (
    <p role="status" className="text-small text-soft">
      Đang tạm tính…
    </p>
  ) : null;
}
