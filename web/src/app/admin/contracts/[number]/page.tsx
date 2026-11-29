import type { Metadata } from "next";
import { Suspense } from "react";

import { ContractManagementPage } from "@/features/contracts/pages/ContractManagementPage";

export const metadata: Metadata = { title: "Chi tiết hợp đồng" };

type Params = PageProps<"/admin/contracts/[number]">["params"];

async function ContractContent({ params }: { params: Params }) {
  const { number } = await params;
  return <ContractManagementPage number={decodeURIComponent(number)} />;
}

export default function Page({
  params,
}: PageProps<"/admin/contracts/[number]">) {
  return (
    <Suspense fallback={null}>
      <ContractContent params={params} />
    </Suspense>
  );
}
