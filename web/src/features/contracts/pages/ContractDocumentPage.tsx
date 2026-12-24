"use client";

import { EmptyState } from "@/components/ui/EmptyState";
import { useDemoState } from "@/lib/demoStore";

import { ContractDocument } from "../components/document/ContractDocument";
import { useContractView } from "../lib/contractView";

export function ContractDocumentPage({ number }: { number: string }) {
  const { loaded, view } = useContractView(number);
  const syncError = useDemoState((state) => state.syncError);
  if (view) return <ContractDocument view={view} />;
  if (!loaded) return <EmptyState>Đang tải hợp đồng…</EmptyState>;
  // The layout already reports a failed load, which is not a missing contract.
  return syncError ? null : <EmptyState>Không tìm thấy hợp đồng.</EmptyState>;
}
