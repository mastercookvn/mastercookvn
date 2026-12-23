import { useDemoState } from "@/lib/demoStore";

/** Looks up a dish category's name among the API's categories. */
export function useCategoryName() {
  const categories = useDemoState((state) => state.categories);
  return (id: string) =>
    categories.find((category) => category.id === id)?.name ?? "";
}
