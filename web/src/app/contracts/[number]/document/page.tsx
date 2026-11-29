import type { Metadata } from "next";

import { ContractDocumentPage } from "@/features/contracts/pages/ContractDocumentPage";

type Props = PageProps<"/contracts/[number]/document">;

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { number } = await params;
  return { title: `Hợp đồng ${number}`, robots: { index: false } };
}

export default async function Page({ params }: Props) {
  const { number } = await params;
  return <ContractDocumentPage number={decodeURIComponent(number)} />;
}
