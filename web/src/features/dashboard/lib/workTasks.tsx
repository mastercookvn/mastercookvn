import { ROUTES } from "@/constants/routes";
import { getDashboard, listDashboardItems } from "@/lib/api/reporting";
import type { components } from "@/lib/api/schema";

type Block = NonNullable<components["schemas"]["DashboardCount"]["block"]>;
export type DashboardItem = components["schemas"]["DashboardItem"];

export type WorkGroupId = "orders" | "contracts" | "operations" | "inventory";

export const WORK_GROUPS: { id: WorkGroupId; label: string }[] = [
  { id: "orders", label: "Đơn & Khảo sát" },
  { id: "contracts", label: "Hợp đồng & Thanh toán" },
  { id: "operations", label: "Bếp & Vận hành" },
  { id: "inventory", label: "Kho & Dụng cụ" },
];

/** What each dashboard block of the API is called, its group, and the screen that handles it. */
export const BLOCKS: Record<
  Block,
  {
    label: string;
    shortLabel: string;
    group: WorkGroupId;
    href: (item: DashboardItem) => string;
  }
> = {
  ORDERS_AWAITING_SURVEY: {
    label: "Đơn chờ khảo sát",
    shortLabel: "chờ khảo sát",
    group: "orders",
    href: (item) => ROUTES.workspaceOrder(item.code ?? ""),
  },
  ORDERS_AWAITING_ACCEPTANCE: {
    label: "Đơn chờ nhận",
    shortLabel: "chờ nhận",
    group: "orders",
    href: (item) => ROUTES.workspaceOrder(item.code ?? ""),
  },
  CONTRACTS_EXPIRING: {
    label: "Hợp đồng sắp hết hạn",
    shortLabel: "sắp hết hạn",
    group: "contracts",
    href: (item) => ROUTES.workspaceContract(item.code ?? ""),
  },
  CONTRACTS_AWAITING_CONFIRMATION: {
    label: "Hợp đồng chờ ký",
    shortLabel: "chờ ký",
    group: "contracts",
    href: (item) => ROUTES.workspaceContract(item.code ?? ""),
  },
  CONTRACTS_AWAITING_DEPOSIT: {
    label: "Hợp đồng chờ cọc",
    shortLabel: "chờ cọc",
    group: "contracts",
    href: (item) => ROUTES.workspaceContract(item.code ?? ""),
  },
  PENDING_ADDENDA: {
    label: "Phụ lục chờ",
    shortLabel: "phụ lục",
    group: "contracts",
    href: () => ROUTES.workspaceContracts,
  },
  MEALS_AWAITING_SETTLEMENT: {
    label: "Chờ quyết toán",
    shortLabel: "quyết toán",
    group: "contracts",
    href: () => ROUTES.workspaceContracts,
  },
  REFUNDS_DUE: {
    label: "Cần hoàn",
    shortLabel: "cần hoàn",
    group: "contracts",
    href: () => ROUTES.workspaceContracts,
  },
  INVENTORY_AWAITING_CLOSE: {
    label: "Kỳ kho chờ chốt",
    shortLabel: "chờ chốt kho",
    group: "inventory",
    href: () => ROUTES.workspaceIngredients,
  },
  MEALS_AWAITING_ISSUE: {
    label: "Bữa cần xuất dụng cụ",
    shortLabel: "xuất dụng cụ",
    group: "operations",
    href: (item) => ROUTES.workspaceMeal(item.mealId ?? item.id ?? ""),
  },
  MEALS_AWAITING_COUNT: {
    label: "Bữa chờ kiểm đếm",
    shortLabel: "kiểm đếm",
    group: "operations",
    href: (item) => ROUTES.workspaceMeal(item.mealId ?? item.id ?? ""),
  },
  EQUIPMENT_BELOW_MINIMUM: {
    label: "Dụng cụ dưới tối thiểu",
    shortLabel: "dưới tối thiểu",
    group: "inventory",
    href: () => ROUTES.workspaceEquipment,
  },
  MEALS_BELOW_SUGGESTED_STAFFING: {
    label: "Bữa thiếu người",
    shortLabel: "thiếu người",
    group: "operations",
    href: (item) => ROUTES.workspaceMeal(item.mealId ?? item.id ?? ""),
  },
  UNPROCESSED_PRICE_PROPOSALS: {
    label: "Đề xuất giá chờ",
    shortLabel: "đề xuất giá",
    group: "inventory",
    href: () => ROUTES.workspaceIngredients,
  },
};

const ITEMS_PER_BLOCK = 20;
const DAY_MS = 864e5;

const isoDay = (offset: number) =>
  new Date(Date.now() + offset * DAY_MS).toISOString().slice(0, 10);

/** The API returns only the blocks the signed-in roles may see. */
export async function loadWork() {
  const range = { from: isoDay(-30), to: isoDay(45) };
  const { counts = [] } = await getDashboard(range);
  const blocks = counts.flatMap(({ block, count }) =>
    block ? [{ block, count: count ?? 0 }] : []
  );
  const items = await Promise.all(
    blocks
      .filter(({ count }) => count > 0)
      .map(async ({ block }) => {
        const page = await listDashboardItems({
          ...range,
          block,
          size: ITEMS_PER_BLOCK,
        });
        return (page.items ?? []).map((item) => ({ block, item }));
      })
  );
  return { blocks, items: items.flat() };
}
