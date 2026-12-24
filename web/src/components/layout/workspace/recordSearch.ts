import { CONTRACT_STATUS_META, ORDER_STATUS_META } from "@/constants/labels";
import { ROUTES } from "@/constants/routes";
import type { DemoState } from "@/lib/demoStore";
import { foldText, matchesSearch } from "@/lib/search";

/** Per record type, so a customer with many orders never hides the contracts. */
const MAX_PER_TYPE = 4;

export type RecordHit = {
  href: string;
  title: string;
  detail: string;
  status: string;
};

/** Orders and contracts matching the code, customer or phone, the whole phrase first, then newest. */
export function searchRecords(
  { orders, contracts }: Pick<DemoState, "orders" | "contracts">,
  query: string
): RecordHit[] {
  if (query.trim() === "") return [];

  const phrase = foldText(query.trim());
  const closestFirst = (hits: RecordHit[]) => {
    const newest = [...hits].reverse();
    const isClose = (hit: RecordHit) =>
      foldText(`${hit.title} ${hit.detail}`).includes(phrase);
    return [
      ...newest.filter(isClose),
      ...newest.filter((hit) => !isClose(hit)),
    ].slice(0, MAX_PER_TYPE);
  };

  const orderHits = orders
    .filter((order) =>
      matchesSearch(query, [
        order.code,
        order.customerName,
        order.customerPhone,
      ])
    )
    .map((order) => ({
      href: ROUTES.workspaceOrder(order.code),
      title: `Đơn ${order.code}`,
      detail: `${order.customerName} · ${order.customerPhone}`,
      status: ORDER_STATUS_META[order.status].label,
    }));

  const contractHits = contracts
    .map((contract) => ({
      contract,
      order: orders.find((order) => order.id === contract.orderId),
    }))
    .filter(({ contract, order }) =>
      matchesSearch(query, [
        contract.number,
        order?.customerName,
        order?.customerPhone,
      ])
    )
    .map(({ contract, order }) => ({
      href: ROUTES.workspaceContract(contract.number),
      title: `Hợp đồng ${contract.number}`,
      detail: [order?.customerName, order?.customerPhone]
        .filter(Boolean)
        .join(" · "),
      status: CONTRACT_STATUS_META[contract.status].label,
    }));

  return [orderHits, contractHits].flatMap(closestFirst);
}
