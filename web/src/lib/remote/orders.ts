"use client";

import { MENU_MODE } from "@/constants/booking";
import {
  acceptOrder,
  createOrder,
  createOrderOnBehalf,
  rejectOrder,
  saveResourcePlan,
  saveSiteSurvey,
} from "@/lib/api/booking";
import { requestCancellation, confirmCancellation } from "@/lib/api/contracts";
import { searchCustomers } from "@/lib/api/accounts";
import { BUSINESS_RULES, type BusinessSettings } from "@/constants/settings";
import type { StaffPosition } from "@/constants/staffing";
import { toInstant } from "@/lib/backend/rules";
import type { SurveyAnswer } from "@/lib/backend/types";
import {
  readDemoState,
  type BookingContact,
  type BookingMeal,
} from "@/lib/demoStore";
import { toLocalPhone } from "@/lib/validation";

import { mutate, once } from "./mutate";

const SEATS_PER_TABLE = BUSINESS_RULES.guestsPerStandardTable;

export function toMealInput(meal: BookingMeal, contact?: BookingContact) {
  const startsAt = toInstant(meal.date, meal.startTime);
  const endsAt = toInstant(meal.date, meal.endTime);
  if (!startsAt || !endsAt) throw new Error("Ngày giờ của bữa không hợp lệ.");
  return {
    eventType: meal.eventType,
    address: meal.address.trim(),
    startsAt,
    endsAt,
    servingTables: meal.servingTables,
    setupTables: meal.setupTables,
    setupChairs: meal.setupTables * SEATS_PER_TABLE,
    ...(meal.mode === MENU_MODE.Set
      ? { menuSetId: meal.setId }
      : { dishIds: [...new Set(meal.dishIds)] }),
    services: meal.services.filter((service) => service.quantity > 0),
    ...(contact && {
      contactName: contact.name.trim(),
      contactPhone: toLocalPhone(contact.phone),
      notes: meal.name.trim(),
    }),
  };
}

export const submitOrder = (contact: BookingContact, meals: BookingMeal[]) =>
  mutate(() => {
    const body = {
      notes: contact.note.trim(),
      meals: meals.map((meal) => toMealInput(meal, contact)),
    };
    return once("order", body, (key) => createOrder(body, key));
  });

export const submitOrderOnBehalf = (
  contact: BookingContact,
  meals: BookingMeal[]
) =>
  mutate(async () => {
    const phone = toLocalPhone(contact.phone);
    const found = await searchCustomers({ phone });
    const customer = found.items?.[0];
    const body = {
      customerName: customer?.name ?? contact.name.trim(),
      customerPhone: phone,
      confirmedCustomerId: customer?.id,
      notes: contact.note.trim(),
      meals: meals.map((meal) =>
        toMealInput(meal, {
          ...contact,
          name: customer?.name ?? contact.name,
        })
      ),
    };
    return once("order-on-behalf", body, (key) =>
      createOrderOnBehalf(body, key)
    );
  });

export const saveSurvey = (input: {
  mealId: string;
  distanceKm: number;
  answers: SurveyAnswer[];
  notes: string;
  equipmentStartsAt: string;
  equipmentEndsAt: string;
  plannedStaffByPosition: Partial<Record<StaffPosition, number>>;
  surcharge: number;
  surchargeReason: string;
}) =>
  mutate(async () => {
    await saveSiteSurvey(input.mealId, {
      distanceKm: input.distanceKm,
      notes: input.notes.trim(),
      answers: input.answers.map((answer, index) => ({
        sortOrder: index,
        ...answer,
      })),
      agreedSurcharge: input.surcharge,
      surchargeReason: input.surchargeReason.trim(),
    });
    await saveResourcePlan(input.mealId, {
      equipmentStartsAt: input.equipmentStartsAt,
      equipmentEndsAt: input.equipmentEndsAt,
      plannedStaffByPosition: input.plannedStaffByPosition,
      manualEquipment: [],
    });
  });

const contractTerms = (settings: BusinessSettings) =>
  [
    `Đặt cọc ${Math.round(settings.minimumDepositRate * 100)}% giá trị mỗi bữa để hợp đồng có hiệu lực.`,
    "Phần còn lại thanh toán sau khi bữa được phục vụ.",
    "Hủy bữa và hoàn cọc theo chính sách của cơ sở tại thời điểm lập hợp đồng.",
    "Dụng cụ hư hỏng hoặc thất lạc do khách được bồi thường theo đơn giá ghi trong hợp đồng.",
  ].join("\n");

/** UC-DT-05: the API holds capacity and issues the contract in one step. */
export const acceptAndIssue = (orderId: string) =>
  mutate(async () => {
    const body = {
      terms: contractTerms(readDemoState().businessSettings.values),
      surcharges: [],
    };
    await once("accept", [orderId, body], (key) =>
      acceptOrder(orderId, key, body)
    );
  });

export const declineOrder = (orderId: string, reason: string) =>
  mutate(() => rejectOrder(orderId, { reason: reason.trim() }));

/** The customer withdraws a pending order: the API models it as cancelling every meal. */
export const withdrawOrder = (orderId: string) =>
  mutate(async () => {
    const mealIds = readDemoState()
      .meals.filter((meal) => meal.orderId === orderId)
      .map((meal) => meal.id);
    const body = { mealIds, reason: "Khách rút đơn" };
    const request = await once("withdraw", body, (key) =>
      requestCancellation(orderId, key, body)
    );
    await once("withdraw-confirm", request.id, (key) =>
      confirmCancellation(request.id ?? "", key)
    );
  });
