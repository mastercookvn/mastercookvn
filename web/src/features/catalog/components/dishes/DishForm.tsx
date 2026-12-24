"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { z } from "zod";

import { FormulaRow } from "@/components/ui/FormulaRow";
import { ImageUploadField } from "@/components/ui/ImageUploadField";
import { useMediaSrc } from "@/components/ui/MediaImage";
import { SelectField } from "@/components/ui/SelectField";
import { TextareaField } from "@/components/ui/TextareaField";
import { TextField } from "@/components/ui/TextField";
import { useToast } from "@/components/ui/Toast";
import { Button } from "@/components/ui/Button";

import {
  formatAmountText,
  formatMoney,
  formatNumber,
  formatRate,
} from "@/lib/format";
import { recipeCost, suggestedDishPrice } from "@/lib/pricing";
import {
  amountTextSchema,
  LIVE_VALIDATION_MODE,
  parseAmountText,
  requiredTextSchema,
} from "@/lib/validation";
import { type CatalogDish } from "@/models/catalog";
import { readDemoState, useDemoState } from "@/lib/demoStore";
import { saveDish } from "@/lib/remote/catalog";

import {
  draftRecipeLine,
  parseRecipe,
  recipeLineError,
  type DraftRecipeLine,
} from "../../lib/recipeDraft";
import { RecipeTable } from "./RecipeTable";
import { BUSINESS_RULES } from "@/constants/settings";
import { useBusinessSettings } from "@/hooks/useBusinessSettings";

export const NEW_DISH_ID = "new";

const dishSchema = z.object({
  name: requiredTextSchema("tên món"),
  description: z.string().trim(),
  price: amountTextSchema("Nhập giá bán"),
});

export function DishForm({
  formId,
  dish,
  onSaved,
}: {
  formId: string;
  dish: CatalogDish | null;
  onSaved: () => void;
}) {
  const settings = useBusinessSettings();
  const showToast = useToast();
  const categories = useDemoState((state) => state.categories);
  const [category, setCategory] = useState(dish?.category ?? "");
  const {
    register,
    handleSubmit,
    setValue,
    control,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(dishSchema),
    mode: LIVE_VALIDATION_MODE,
    defaultValues: {
      name: dish?.name ?? "",
      description: dish?.description ?? "",
      price: dish ? formatNumber(dish.price) : "",
    },
  });
  const name = useWatch({ control, name: "name" });
  const price = parseAmountText(useWatch({ control, name: "price" }));
  const savedImage = useMediaSrc(dish?.imageKey);
  /** Undefined keeps the saved photo, null removes it, a data URL replaces it. */
  const [upload, setUpload] = useState<string | null | undefined>(undefined);
  const image = upload === undefined ? savedImage : upload;
  const ingredients = useDemoState((state) => state.ingredients);
  const [recipe, setRecipe] = useState<DraftRecipeLine[]>(() => {
    const saved = dish ? (readDemoState().recipes[dish.id] ?? []) : [];
    return saved.length > 0
      ? saved.map((line) =>
          draftRecipeLine(
            line.ingredient,
            String(line.quantity).replace(".", ",")
          )
        )
      : [draftRecipeLine()];
  });
  const [showRecipeErrors, setShowRecipeErrors] = useState(false);
  const parsedRecipe = parseRecipe(recipe);
  const cost = recipeCost(parsedRecipe, ingredients);
  const suggested = suggestedDishPrice(cost, settings);
  const priceGap = price - suggested;
  const save = handleSubmit(async (values) => {
    if (recipe.some(recipeLineError)) {
      setShowRecipeErrors(true);
      showToast("Định lượng còn dòng nhập dở.", "error");
      return;
    }
    const keep = upload === undefined;
    const outcome = await saveDish(
      dish?.id ?? null,
      {
        categoryId: category || categories[0]?.id || "",
        name: values.name,
        description: values.description,
        standardPrice: values.price,
        imageId: keep ? dish?.imageId : undefined,
        externalImageUrl: keep ? dish?.externalImageUrl : undefined,
        available: dish?.active ?? true,
      },
      upload ?? null,
      parsedRecipe
    );
    if (!outcome.ok) {
      showToast(outcome.errors[0], "error");
      return;
    }
    showToast(
      dish
        ? "Đã lưu. Hợp đồng đã chốt giữ giá cũ."
        : `Đã thêm món ${values.name}`
    );
    onSaved();
  });

  return (
    <form id={formId} className="l-stack" noValidate onSubmit={save}>
      <ImageUploadField
        id="dish-image"
        label="Ảnh món"
        value={image}
        alt={name || "Ảnh món"}
        onChange={setUpload}
      />
      <TextField
        id="dish-name"
        label="Tên món"
        {...register("name")}
        error={errors.name?.message}
      />
      <SelectField
        id="dish-category"
        label="Loại món"
        options={categories.map(({ id, name: label }) => ({
          value: id,
          label,
        }))}
        value={category || (categories[0]?.id ?? "")}
        onValueChange={setCategory}
      />
      <TextareaField
        id="dish-description"
        label="Mô tả"
        {...register("description")}
      />
      <fieldset className="form-section">
        <legend>
          Định lượng cho 1 bàn chuẩn {BUSINESS_RULES.guestsPerStandardTable}{" "}
          người
        </legend>
        <RecipeTable
          lines={recipe}
          ingredients={ingredients}
          showErrors={showRecipeErrors}
          onChange={setRecipe}
        />
      </fieldset>
      <fieldset className="form-section">
        <legend>Giá bán</legend>
        <FormulaRow
          dividend={{
            label: "Chi phí nguyên liệu",
            value: formatMoney(cost),
            note: "1 bàn, theo giá hiện hành",
          }}
          divisor={{
            label: "Food cost mục tiêu",
            value: formatRate(settings.targetFoodCost),
            note: "Chung cho mọi món",
          }}
          result={{
            label: "Giá gợi ý",
            value: cost > 0 ? formatMoney(suggested) : "—",
            note:
              cost > 0 ? (
                <Button
                  size="sm"
                  disabled={price === suggested}
                  onClick={() =>
                    setValue("price", formatNumber(suggested), {
                      shouldValidate: true,
                      shouldDirty: true,
                    })
                  }
                >
                  {price === suggested ? "Đang dùng giá này" : "Dùng giá này"}
                </Button>
              ) : (
                "Nhập định lượng để tính"
              ),
          }}
        />
        <TextField
          id="dish-price"
          label="Giá bán (đ / bàn chuẩn)"
          inputMode="numeric"
          {...register("price", {
            onChange: (event) =>
              setValue("price", formatAmountText(event.target.value)),
          })}
          error={errors.price?.message}
          hint={[
            cost > 0 && price > 0 && priceGap !== 0
              ? `${priceGap > 0 ? "Cao" : "Thấp"} hơn giá gợi ý ${formatMoney(Math.abs(priceGap))}.`
              : null,
            "Hợp đồng đã chốt giữ giá cũ.",
          ]
            .filter(Boolean)
            .join(" ")}
        />
      </fieldset>
    </form>
  );
}
