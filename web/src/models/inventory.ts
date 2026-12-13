import type { MediaKey } from "@/lib/media";

export type Ingredient = {
  name: string;
  unit: string;
  price: number;
  usedIn: string;
  imageKey?: MediaKey;
};
