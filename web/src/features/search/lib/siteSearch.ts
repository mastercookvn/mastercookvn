import { DISH_CATEGORY_LABEL } from "@/constants/catalog";
import { ROUTES } from "@/constants/routes";
import { MENU_TAB, SITE_ANCHOR, SITE_LINK } from "@/constants/siteAnchors";
import type { MediaKey } from "@/lib/media";
import { foldText, matchesSearch } from "@/lib/search";
import {
  menuSetDishes,
  menuSetPriceFrom,
  type CatalogDish,
  type MenuSet,
  type Service,
} from "@/models/catalog";

export const SEARCH_GROUP = {
  Dish: "dish",
  MenuSet: "menuSet",
  Service: "service",
  Info: "info",
} as const;

export type SearchGroup = (typeof SEARCH_GROUP)[keyof typeof SEARCH_GROUP];

export const SEARCH_GROUP_LABEL: Record<SearchGroup, string> = {
  [SEARCH_GROUP.Dish]: "Món ăn",
  [SEARCH_GROUP.MenuSet]: "Set thực đơn",
  [SEARCH_GROUP.Service]: "Dịch vụ",
  [SEARCH_GROUP.Info]: "Trang và chính sách",
};

const GROUP_ORDER: SearchGroup[] = [
  SEARCH_GROUP.Dish,
  SEARCH_GROUP.MenuSet,
  SEARCH_GROUP.Service,
  SEARCH_GROUP.Info,
];

export type SearchEntry = {
  key: string;
  group: SearchGroup;
  title: string;
  meta: string;
  href: string;
  /** Element id on the target page to scroll to and spotlight. */
  anchor?: string;
  price?: number;
  priceUnit?: string;
  imageKey?: MediaKey;
  /** Text matched besides the title. */
  keywords: string[];
};

export type SearchGroupResult = {
  group: SearchGroup;
  entries: SearchEntry[];
  total: number;
  /** The full list on its own page, when more matched than are shown. */
  moreHref?: string;
};

const info = (
  key: string,
  title: string,
  meta: string,
  href: string,
  keywords: string[],
  anchor?: string
): SearchEntry => ({
  key: `info-${key}`,
  group: SEARCH_GROUP.Info,
  title,
  meta,
  href,
  anchor,
  keywords,
});

/** Customer pages, offered before anything is typed. */
export const PAGE_ENTRIES: SearchEntry[] = [
  info(
    "booking",
    "Đặt tiệc",
    "Chọn ngày, món và dịch vụ, xem tạm tính ngay",
    ROUTES.booking,
    ["đặt bàn", "báo giá", "tạm tính", "tiệc cưới", "đám giỗ", "họp mặt"]
  ),
  info(
    "menu",
    "Thực đơn",
    "Món ăn và set thực đơn, giá theo bàn",
    ROUTES.menu,
    ["món", "set", "giá món"]
  ),
  info(
    "services",
    "Dịch vụ và chính sách",
    "Dịch vụ đi kèm, đặt cọc, hoàn tiền",
    ROUTES.services,
    ["điều khoản", "chính sách"]
  ),
  info(
    "lookup",
    "Tra cứu đơn",
    "Xem tình trạng đơn bằng mã đơn",
    ROUTES.lookup,
    ["mã đơn", "kiểm tra", "trạng thái", "hợp đồng"]
  ),
  info(
    "account",
    "Tài khoản của tôi",
    "Đơn, hợp đồng và thanh toán của bạn",
    ROUTES.account,
    ["đơn của tôi", "thanh toán", "hợp đồng", "đăng nhập"]
  ),
];

const POLICY_ENTRIES: SearchEntry[] = [
  info(
    "policy-tables",
    "Cách tính bàn và lượt khách",
    "Bàn ăn, bàn bày cùng lúc và nhân viên phục vụ",
    SITE_LINK.policy(SITE_ANCHOR.policyTables),
    ["số bàn", "lượt", "phục vụ", "nhân viên", "bày bàn"],
    SITE_ANCHOR.policyTables
  ),
  info(
    "policy-deposit",
    "Đặt cọc",
    "Mức cọc, hạn cọc và khi hợp đồng có hiệu lực",
    SITE_LINK.policy(SITE_ANCHOR.policyDeposit),
    ["cọc", "thanh toán", "giữ chỗ", "hợp đồng"],
    SITE_ANCHOR.policyDeposit
  ),
  info(
    "policy-changes",
    "Đổi món, thêm bớt bàn",
    "Hạn đổi món và thay đổi số bàn trước ngày tiệc",
    SITE_LINK.policy(SITE_ANCHOR.policyChanges),
    ["đổi món", "thêm bàn", "bớt bàn", "thay đổi"],
    SITE_ANCHOR.policyChanges
  ),
  info(
    "policy-refund",
    "Hoàn tiền khi hủy tiệc",
    "Số tiền được hoàn theo thời điểm hủy",
    SITE_LINK.policy(SITE_ANCHOR.policyRefund),
    ["hủy", "hoàn tiền", "hủy tiệc", "trả lại"],
    SITE_ANCHOR.policyRefund
  ),
  info(
    "policy-equipment",
    "Dụng cụ và bồi thường",
    "Bàn ghế, bát đũa mang đến và đồ hư hỏng",
    SITE_LINK.policy(SITE_ANCHOR.policyEquipment),
    ["bàn ghế", "bát đũa", "ly", "nồi lẩu", "hư hỏng", "mất", "bồi thường"],
    SITE_ANCHOR.policyEquipment
  ),
  info(
    "policy-delivery",
    "Vận chuyển và thời gian đặt trước",
    "Phí vận chuyển theo km, đặt trước bao lâu, thuế",
    SITE_LINK.policy(SITE_ANCHOR.policyDelivery),
    ["vận chuyển", "giao", "ship", "km", "đặt trước", "thuế"],
    SITE_ANCHOR.policyDelivery
  ),
];

/** What a customer can find: active dishes, sets and services, pages and policies. */
export function siteSearchEntries({
  dishes,
  menuSets,
  services,
}: {
  dishes: readonly CatalogDish[];
  menuSets: readonly MenuSet[];
  services: readonly Service[];
}): SearchEntry[] {
  const activeDishes = dishes.filter((dish) => dish.active);
  return [
    ...activeDishes.map((dish): SearchEntry => ({
      key: `dish-${dish.id}`,
      group: SEARCH_GROUP.Dish,
      title: dish.name,
      meta: DISH_CATEGORY_LABEL[dish.category],
      href: SITE_LINK.dish(dish.id),
      anchor: SITE_ANCHOR.dish(dish.id),
      price: dish.price,
      priceUnit: "bàn",
      imageKey: dish.imageKey,
      keywords: [DISH_CATEGORY_LABEL[dish.category], dish.description],
    })),
    ...menuSets
      .filter((set) => set.active !== false)
      .map((set): SearchEntry => {
        const setDishes = menuSetDishes(set, activeDishes);
        return {
          key: `set-${set.id}`,
          group: SEARCH_GROUP.MenuSet,
          title: set.name,
          meta: `${set.dishIds.length} món · ${set.suitableFor}`,
          href: SITE_LINK.menuSet(set.id),
          anchor: SITE_ANCHOR.menuSet(set.id),
          price: menuSetPriceFrom(set, dishes),
          priceUnit: "bàn",
          imageKey: dishes.find((dish) => dish.id === set.imageDishId)
            ?.imageKey,
          keywords: [
            set.suitableFor,
            set.description,
            ...setDishes.map((dish) => dish.name),
          ],
        };
      }),
    ...services
      .filter((service) => service.active !== false)
      .map((service): SearchEntry => ({
        key: `service-${service.id}`,
        group: SEARCH_GROUP.Service,
        title: service.name,
        meta: service.description,
        href: SITE_LINK.service(service.id),
        anchor: SITE_ANCHOR.service(service.id),
        price: service.price,
        priceUnit: service.unit,
        imageKey: service.imageKey,
        keywords: [service.unit, service.description],
      })),
    ...PAGE_ENTRIES,
    ...POLICY_ENTRIES,
  ];
}

/** Title starting with the query first, then title matches, then other matches. */
const rank = (entry: SearchEntry, query: string) => {
  const title = foldText(entry.title);
  if (title.startsWith(foldText(query.trim()))) return 0;
  return matchesSearch(query, [entry.title]) ? 1 : 2;
};

const moreHref = (group: SearchGroup, query: string) => {
  if (group === SEARCH_GROUP.Dish) {
    return SITE_LINK.menuSearch(MENU_TAB.Dishes, query);
  }
  if (group === SEARCH_GROUP.MenuSet) {
    return SITE_LINK.menuSearch(MENU_TAB.Sets, query);
  }
  if (group === SEARCH_GROUP.Service) return SITE_LINK.servicesSearch(query);
  return undefined;
};

export function searchSite(
  entries: readonly SearchEntry[],
  query: string,
  perGroup: number
): SearchGroupResult[] {
  if (!query.trim()) return [];
  const matches = entries
    .filter((entry) => matchesSearch(query, [entry.title, ...entry.keywords]))
    .map((entry) => ({ entry, rank: rank(entry, query) }))
    .sort((a, b) => a.rank - b.rank)
    .map(({ entry }) => entry);
  return GROUP_ORDER.flatMap((group) => {
    const inGroup = matches.filter((entry) => entry.group === group);
    if (!inGroup.length) return [];
    return [
      {
        group,
        entries: inGroup.slice(0, perGroup),
        total: inGroup.length,
        moreHref:
          inGroup.length > perGroup ? moreHref(group, query.trim()) : undefined,
      },
    ];
  });
}
