import { type ClassValue, clsx } from "clsx";
import { extendTailwindMerge } from "tailwind-merge";

// tailwind-merge would otherwise read text-14-5 or text-body as a colour.
const twMerge = extendTailwindMerge({
  extend: {
    theme: {
      text: [
        "caption",
        "body-sm",
        "body",
        "body-lg",
        "title-sm",
        "title",
        "headline",
        "display",
        "hero",
        "10-5",
        "11",
        "11-5",
        "12",
        "12-5",
        "13",
        "13-5",
        "14",
        "14-5",
        "15",
        "15-5",
        "17",
        "18",
        "20",
        "22",
        "24",
        "27",
      ],
    },
  },
});

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}
