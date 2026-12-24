import type { MediaKey } from "@/lib/media";

export type Ingredient = {
  id: string;
  name: string;
  unit: string;
  price: number;
  usedIn: string;
  imageKey?: MediaKey;
};
