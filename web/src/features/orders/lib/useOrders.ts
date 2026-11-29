"use client";

import { contractOfOrder, mealsOfOrder } from "@/lib/backend/selectors";
import { formatInstantDate } from "@/lib/backend/rules";
import type { Contract, Meal, Order } from "@/lib/backend/types";
import { useDemoState, type DemoState } from "@/lib/demoStore";
import type { OrderRow } from "@/models/orders";

export type WorkspaceOrder = OrderRow & {
  order: Order;
  mealDetails: Meal[];
  contract: Contract | null;
};

function toWorkspaceOrder(state: DemoState, order: Order): WorkspaceOrder {
  const meals = mealsOfOrder(state, order.id);
  return {
    code: order.code,
    customer: order.customerName,
    phone: order.customerPhone,
    meals: meals.length,
    firstDate: meals[0] ? formatInstantDate(meals[0].startsAt) : "",
    channel: order.channel,
    total: meals.reduce((sum, meal) => sum + meal.price.total, 0),
    status: order.status,
    order,
    mealDetails: meals,
    contract: contractOfOrder(state, order.id),
  };
}

export function useWorkspaceOrders() {
  const state = useDemoState((current) => current);
  return [...state.orders]
    .reverse()
    .map((order) => toWorkspaceOrder(state, order));
}

export function useWorkspaceOrder(code: string) {
  const state = useDemoState((current) => current);
  const order = state.orders.find((item) => item.code === code);
  return order ? toWorkspaceOrder(state, order) : undefined;
}
