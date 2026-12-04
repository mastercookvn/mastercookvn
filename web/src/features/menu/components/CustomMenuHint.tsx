"use client";

import { Alert } from "@/components/ui/Alert";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";

export function CustomMenuHint() {
  const { recommendedDishCount } = useBusinessSettings();
  return (
    <Alert tone="info">
      Muốn tự chọn món? Nên chọn từ {recommendedDishCount} món trở lên khi đặt
      tiệc.
    </Alert>
  );
}
