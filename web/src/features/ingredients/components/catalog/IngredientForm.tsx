"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { z } from "zod";

import { Alert } from "@/components/ui/Alert";
import { SuggestField } from "@/components/ui/SuggestField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { INGREDIENT_UNITS, unitCode, unitName } from "@/constants/inventory";
import { createIngredient, updateIngredient } from "@/lib/api/catalog";
import { apiErrorMessage } from "@/lib/api/error";
import { formatAmountText, formatNumber } from "@/lib/format";
import {
  LIVE_VALIDATION_MODE,
  parseAmountText,
  requiredTextSchema,
} from "@/lib/validation";

import type { IngredientView } from "../../lib/useInventory";

const ingredientSchema = (others: IngredientView[]) =>
  z.object({
    name: requiredTextSchema("tên nguyên liệu").refine(
      (name) =>
        !others.some(
          (other) => other.name?.toLowerCase() === name.toLowerCase()
        ),
      "Đã có nguyên liệu này"
    ),
    unit: requiredTextSchema("đơn vị chuẩn"),
    price: z
      .string()
      .trim()
      .min(1, "Nhập giá hiện hành")
      .transform(parseAmountText),
  });

export function IngredientForm({
  formId,
  ingredient,
  ingredients,
  onSaved,
}: {
  formId: string;
  /** Null adds an ingredient. */
  ingredient: IngredientView | null;
  ingredients: IngredientView[];
  onSaved: () => void;
}) {
  const showToast = useToast();
  const [submitError, setSubmitError] = useState<string | null>(null);
  // The edited ingredient's own unit comes first so saving never respells it.
  const unitsInUse = [ingredient, ...ingredients].flatMap(
    (item) => item?.standardUnit ?? []
  );
  const unitSuggestions = [
    ...new Set([...unitsInUse, ...INGREDIENT_UNITS].map(unitName)),
  ];
  const {
    control,
    register,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(
      ingredientSchema(
        ingredients.filter((other) => other.id !== ingredient?.id)
      )
    ),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: {
      name: ingredient?.name ?? "",
      unit: unitName(ingredient?.standardUnit),
      price: ingredient ? formatNumber(ingredient.currentPrice ?? 0) : "",
    },
  });

  const save = handleSubmit(async ({ name, unit, price }) => {
    setSubmitError(null);
    const body = {
      name,
      standardUnit: unitCode(unit, unitsInUse),
      currentPrice: price,
      active: ingredient?.active ?? true,
    };
    try {
      if (ingredient) {
        await updateIngredient(ingredient.id ?? "", body);
        showToast(
          price === ingredient.currentPrice
            ? `Đã lưu ${name}`
            : `Đã đổi giá ${name}. Giá bán món không tự đổi; xem món bị ảnh hưởng ở tab Đề xuất giá.`
        );
      } else {
        await createIngredient(body);
        showToast(`Đã thêm ${name}. Dùng được ngay trong phiếu nhập.`);
      }
      onSaved();
    } catch (error) {
      setSubmitError(apiErrorMessage(error));
    }
  });

  return (
    <form id={formId} className="l-stack" noValidate onSubmit={save}>
      {submitError ? <Alert tone="error">{submitError}</Alert> : null}
      <TextField
        id="ingredient-name"
        label="Tên nguyên liệu"
        placeholder="Mực ống"
        {...register("name")}
        error={errors.name?.message}
      />
      <div className="l-grid l-grid-2">
        <Controller
          control={control}
          name="unit"
          render={({ field }) => (
            <SuggestField
              id="ingredient-unit"
              label="Đơn vị chuẩn"
              placeholder="Chọn hoặc gõ đơn vị"
              suggestions={unitSuggestions}
              value={field.value}
              onValueChange={field.onChange}
              onBlur={field.onBlur}
              error={errors.unit?.message}
              hint={
                ingredient
                  ? "Không đổi được đơn vị khi nguyên liệu đã có định lượng, phiếu nhập hoặc kiểm kê."
                  : undefined
              }
            />
          )}
        />
        <TextField
          id="ingredient-price"
          label="Giá hiện hành (đ / đơn vị)"
          inputMode="numeric"
          {...register("price", {
            onChange: (event) =>
              setValue("price", formatAmountText(event.target.value)),
          })}
          error={errors.price?.message}
        />
      </div>
    </form>
  );
}
