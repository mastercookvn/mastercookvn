import type { OrderChannel } from "@/constants/orders";
import type { OrderStatus } from "@/constants/statuses";

export type OrderRow = {
  code: string;
  customer: string;
  phone: string;
  meals: number;
  firstDate: string;
  channel: OrderChannel;
  total: number;
  status: OrderStatus;
};
