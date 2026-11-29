import { env } from "@/lib/env";

export const siteConfig = {
  name: "MasterCook VN",
  description:
    "Dịch vụ nấu tiệc, giao món và phục vụ tận nơi trong phạm vi 20 km.",
  url: env.NEXT_PUBLIC_SITE_URL,
  locale: "vi_VN",
  themeColor: "#f8f7f2",
  /** Placeholder (V10). */
  phone: "0900 000 000",
  /**
   * Party B on the printed contract. Placeholder (V10): empty fields print as
   * a dotted line to fill by hand until the business gives its registration.
   */
  legal: {
    name: "Cơ sở dịch vụ nấu tiệc MasterCook VN",
    address: "",
    taxCode: "",
    representative: "",
    representativeTitle: "Chủ cơ sở",
    bankAccount: "",
    signingPlace: "TP. Hồ Chí Minh",
  },
} as const;
