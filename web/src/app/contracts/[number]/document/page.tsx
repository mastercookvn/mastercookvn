import type { Metadata } from "next";
import { Suspense } from "react";

import { ContractDocumentPage } from "@/features/contracts/pages/ContractDocumentPage";

type Props = PageProps<"/contracts/[number]/document">;
type Params = Props["params"];

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { number } = await params;
  return { title: `Hợp đồng ${number}`, robots: { index: false } };
}

async function ContractContent({ params }: { params: Params }) {
  const { number } = await params;
  return <ContractDocumentPage number={decodeURIComponent(number)} />;
}

export default function Page({ params }: Props) {
  return (
    <Suspense fallback={null}>
      <ContractContent params={params} />
    </Suspense>
  );
}
