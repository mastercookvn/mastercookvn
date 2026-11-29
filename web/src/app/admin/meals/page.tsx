import type { Metadata } from "next";

import { PageHeader } from "@/components/layout/workspace/PageHeader";

import { MealsIndex } from "@/features/meals/components/queue/MealsIndex";

export const metadata: Metadata = { title: "Vận hành bữa" };

export default function Page() {
  return (
    <div className="l-stack gap-4">
      <PageHeader screen="meals" />
      <MealsIndex />
    </div>
  );
}
