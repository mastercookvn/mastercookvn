"use client";

import { usePathname } from "next/navigation";
import { Suspense, useEffect } from "react";

import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { useDemoState } from "@/lib/demoStore";
import { refreshRemote } from "@/lib/remote/sync";

/** Other people change records too, so reload on each screen and when the tab returns. */
function ReloadOnNavigation() {
  const pathname = usePathname();
  useEffect(() => {
    void refreshRemote();
  }, [pathname]);
  return null;
}

export function RemoteSync() {
  const error = useDemoState((state) => state.syncError);

  useEffect(() => {
    const reload = () => void refreshRemote();
    window.addEventListener("focus", reload);
    return () => window.removeEventListener("focus", reload);
  }, []);

  return (
    <>
      <Suspense fallback={null}>
        <ReloadOnNavigation />
      </Suspense>
      {error ? (
        <Alert tone="error">
          Chưa tải được dữ liệu từ máy chủ: {error}{" "}
          <Button size="sm" onClick={() => void refreshRemote()}>
            Thử lại
          </Button>
        </Alert>
      ) : null}
    </>
  );
}
