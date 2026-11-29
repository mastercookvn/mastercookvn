"use client";

import { ServicePicker } from "@/components/ui/ServicePicker";
import { TextField } from "@/components/ui/TextField";
import { useDemoState, type BookingMeal } from "@/lib/demoStore";

export function MealServiceFields({
  meal,
  idPrefix,
  onChange,
}: {
  meal: BookingMeal;
  idPrefix: string;
  onChange: (patch: Partial<BookingMeal>) => void;
}) {
  const services = useDemoState((state) => state.services);

  return (
    <>
      <ServicePicker
        selected={meal.services.map((line) => line.serviceId)}
        onChange={(serviceIds) =>
          onChange({
            services: serviceIds.map((serviceId) => ({
              serviceId,
              quantity:
                meal.services.find((line) => line.serviceId === serviceId)
                  ?.quantity ?? 1,
            })),
          })
        }
      />
      {meal.services.length ? (
        <div className="l-grid l-grid-3">
          {meal.services.map((line) => {
            const service = services.find((item) => item.id === line.serviceId);
            return (
              <TextField
                key={line.serviceId}
                id={`${idPrefix}-service-${line.serviceId}`}
                label={`${service?.name ?? "Dịch vụ"} (${service?.unit ?? ""})`}
                type="number"
                min={1}
                inputMode="numeric"
                value={line.quantity}
                onChange={(event) =>
                  onChange({
                    services: meal.services.map((item) =>
                      item.serviceId === line.serviceId
                        ? {
                            ...item,
                            quantity: Math.max(
                              1,
                              Math.floor(Number(event.target.value) || 1)
                            ),
                          }
                        : item
                    ),
                  })
                }
              />
            );
          })}
        </div>
      ) : null}
    </>
  );
}
