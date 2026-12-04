import { ROUTES } from "./routes";

export const MENU_TAB = {
  Dishes: "dishes",
  Sets: "sets",
} as const;

export type MenuTab = (typeof MENU_TAB)[keyof typeof MENU_TAB];

/** Element ids on storefront pages that the site search scrolls to. */
export const SITE_ANCHOR = {
  dish: (id: string) => `dish-${id}`,
  menuSet: (id: string) => `set-${id}`,
  service: (id: string) => `service-${id}`,
  policyTables: "policy-tables",
  policyDeposit: "policy-deposit",
  policyChanges: "policy-changes",
  policyRefund: "policy-refund",
  policyEquipment: "policy-equipment",
  policyDelivery: "policy-delivery",
} as const;

export const SITE_LINK = {
  dish: (id: string) =>
    `${ROUTES.menu}?tab=${MENU_TAB.Dishes}#${SITE_ANCHOR.dish(id)}`,
  menuSet: (id: string) =>
    `${ROUTES.menu}?tab=${MENU_TAB.Sets}#${SITE_ANCHOR.menuSet(id)}`,
  service: (id: string) => `${ROUTES.services}#${SITE_ANCHOR.service(id)}`,
  policy: (anchor: string) => `${ROUTES.services}#${anchor}`,
  menuSearch: (tab: MenuTab, query: string) =>
    `${ROUTES.menu}?tab=${tab}&q=${encodeURIComponent(query)}`,
  servicesSearch: (query: string) =>
    `${ROUTES.services}?q=${encodeURIComponent(query)}`,
} as const;
