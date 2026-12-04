"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { FormProvider, useForm } from "react-hook-form";

import { ClipboardIcon, PlusIcon } from "@/components/icons";
import { Alert } from "@/components/ui/Alert";
import { Button } from "@/components/ui/Button";
import { useToast } from "@/components/ui/Toast";
import { ORDER_CHANNEL } from "@/constants/orders";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";
import { useToday } from "@/hooks/useToday";
import { submitOrder } from "@/lib/backend/actions";
import { dispatch, useSession } from "@/lib/backend/client";
import {
  NEW_BOOKING_MEAL,
  useDemoState,
  type BookingMeal,
} from "@/lib/demoStore";
import { LIVE_VALIDATION_MODE, toLocalPhone } from "@/lib/validation";

import { MealInfoCard } from "@/features/booking/components/event/MealInfoCard";
import { copyMeal } from "@/features/booking/lib/copyMeal";
import { BookingMealCard } from "@/features/booking/components/flow/BookingMealCard";
import { MealMenuFields } from "@/features/booking/components/menu/MealMenuFields";
import { MealServiceFields } from "@/features/booking/components/services/MealServiceFields";
import {
  mealInfoFieldErrors,
  mealMenuErrors,
} from "@/features/booking/lib/estimate";

import { CustomerLookupForm } from "./CustomerLookupForm";
import { onBehalfSchema } from "./onBehalfSchema";
import { OrderSummary } from "./OrderSummary";

export function OnBehalfOrderForm({
  formId,
  onSaved,
}: {
  formId: string;
  onSaved: () => void;
}) {
  const showToast = useToast();
  const session = useSession();
  const today = useToday();
  const settings = useBusinessSettings();
  const [meals, setMeals] = useState<BookingMeal[]>([NEW_BOOKING_MEAL]);
  const [submissionKey] = useState(() => crypto.randomUUID());
  const [showErrors, setShowErrors] = useState(false);
  const orders = useDemoState((state) => state.orders);
  const dishes = useDemoState((state) => state.dishes);
  const menuSets = useDemoState((state) => state.menuSets);
  const services = useDemoState((state) => state.services);
  const catalog = { dishes, menuSets, services };
  const form = useForm({
    resolver: zodResolver(onBehalfSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: { customerPhone: "", customerName: "", note: "" },
  });

  const infoErrors = meals.map((meal) =>
    mealInfoFieldErrors(meal, today, settings)
  );
  const menuErrors = meals.map((meal) => mealMenuErrors(meal, catalog));
  const mealErrors = meals.map((_, index) => [
    ...Object.values(infoErrors[index]),
    ...menuErrors[index],
  ]);
  const updateMeal = (index: number, patch: Partial<BookingMeal>) =>
    setMeals(
      meals.map((meal, i) => (i === index ? { ...meal, ...patch } : meal))
    );

  const save = form.handleSubmit((values) => {
    setShowErrors(true);
    if (mealErrors.some((errors) => errors.length)) return;
    const existing = orders.find(
      (order) =>
        toLocalPhone(order.customerPhone) === toLocalPhone(values.customerPhone)
    );
    const outcome = dispatch(
      submitOrder,
      {
        contact: {
          name: existing?.customerName ?? values.customerName,
          phone: values.customerPhone,
          note: values.note,
        },
        meals,
        channel: ORDER_CHANNEL.OnBehalf,
        submissionKey,
      },
      session?.name ?? "Tư vấn"
    );
    if (!outcome.ok) {
      showToast(outcome.errors[0], "error");
      return;
    }
    showToast(`Đã tạo đơn ${outcome.value.code}, chờ khảo sát`);
    onSaved();
  });

  return (
    <FormProvider {...form}>
      <form
        id={formId}
        className="l-grid l-grid-main"
        noValidate
        onSubmit={(event) => {
          setShowErrors(true);
          void save(event);
        }}
      >
        <div className="l-stack gap-4">
          <CustomerLookupForm />
          {meals.map((meal, index) => (
            <div key={index} className="l-stack gap-4">
              <MealInfoCard
                meal={meal}
                index={index}
                errors={showErrors ? infoErrors[index] : {}}
                removable={meals.length > 1}
                onChange={(patch) => updateMeal(index, patch)}
                onCopyPrevious={
                  index > 0
                    ? () =>
                        setMeals(
                          meals.map((current, i) =>
                            i === index
                              ? copyMeal(meals[index - 1], current)
                              : current
                          )
                        )
                    : undefined
                }
                onRemove={() => setMeals(meals.filter((_, i) => i !== index))}
              />
              <BookingMealCard
                meal={meal}
                index={index}
                errors={showErrors ? menuErrors[index] : []}
              >
                <div className="meal-field-group">
                  <h4>Thực đơn</h4>
                  <MealMenuFields
                    meal={meal}
                    idPrefix={`behalf-${index}`}
                    onChange={(patch) => updateMeal(index, patch)}
                  />
                </div>
                <div className="meal-field-group">
                  <h4>Dịch vụ</h4>
                  <MealServiceFields
                    meal={meal}
                    idPrefix={`behalf-${index}`}
                    onChange={(patch) => updateMeal(index, patch)}
                  />
                </div>
              </BookingMealCard>
            </div>
          ))}
          <div className="l-row gap-2">
            <Button onClick={() => setMeals([...meals, NEW_BOOKING_MEAL])}>
              <PlusIcon size={18} />
              Thêm bữa
            </Button>
            <Button
              onClick={() =>
                setMeals([
                  ...meals,
                  copyMeal(meals[meals.length - 1], { date: "" }),
                ])
              }
            >
              <ClipboardIcon size={18} />
              Thêm bữa giống bữa {meals.length}
            </Button>
          </div>
          {showErrors && mealErrors.some((errors) => errors.length) ? (
            <Alert tone="error">
              Kiểm tra lại các bữa còn thiếu thông tin.
            </Alert>
          ) : null}
        </div>
        <OrderSummary meals={meals} />
      </form>
    </FormProvider>
  );
}
