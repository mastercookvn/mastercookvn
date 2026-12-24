"use client";

import { ServicePicker } from "@/components/ui/ServicePicker";
import { CountField } from "@/components/ui/CountInput";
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
              <CountField
                key={line.serviceId}
                id={`${idPrefix}-service-${line.serviceId}`}
                label={`${service?.name ?? "Dịch vụ"} (${service?.unit ?? ""})`}
                value={line.quantity}
                onValueChange={(quantity) =>
                  quantity > 0 &&
                  onChange({
                    services: meal.services.map((item) =>
                      item.serviceId === line.serviceId
                        ? {
                            ...item,
                            quantity,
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
