import type { Metadata } from "next";

import { MealListPage } from "@/features/meals/pages/MealListPage";

export const metadata: Metadata = { title: "Vận hành bữa" };

export default function Page() {
  return <MealListPage />;
}
