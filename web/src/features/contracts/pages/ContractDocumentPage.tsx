"use client";

import { EmptyState } from "@/components/ui/EmptyState";

import { ContractDocument } from "../components/document/ContractDocument";
import { useContractView } from "../lib/contractView";

export function ContractDocumentPage({ number }: { number: string }) {
  const { loaded, view } = useContractView(number);
  if (view) return <ContractDocument view={view} />;
  return loaded ? <EmptyState>Không tìm thấy hợp đồng.</EmptyState> : null;
}
