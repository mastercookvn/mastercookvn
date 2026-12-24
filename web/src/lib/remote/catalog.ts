"use client";

import {
  createDish,
  createMenuSet,
  createService,
  updateDish,
  updateMenuSet,
  updateRecipe,
  updateService,
} from "@/lib/api/catalog";
import { createStaff, updateStaff } from "@/lib/api/staffing";
import type { components } from "@/lib/api/schema";
import type { RecipeLine } from "@/lib/pricing";
import { readDemoState } from "@/lib/demoStore";

import { uploadDataUrl } from "./contracts";
import { forgetRecipes } from "./load";
import { mutate } from "./mutate";

type Schemas = components["schemas"];

export const saveDish = (
  dishId: string | null,
  input: Schemas["DishInput"],
  /** A newly picked photo, as a data URL. */
  photo: string | null,
  recipe: RecipeLine[] | null
) =>
  mutate(async () => {
    const body = photo
      ? {
          ...input,
          imageId: await uploadDataUrl(photo, "DISH_IMAGE"),
          externalImageUrl: undefined,
        }
      : input;
    const dish = dishId
      ? await updateDish(dishId, body)
      : await createDish(body);
    const { ingredients, recipes } = readDemoState();
    // The API takes no empty recipe: skip it for a dish that never had one.
    if (recipe && (recipe.length || recipes[dishId ?? ""]?.length)) {
      forgetRecipes(dish.id);
      await updateRecipe(dish.id ?? "", {
        lines: recipe.map((line) => ({
          ingredientId:
            ingredients.find((item) => item.name === line.ingredient)?.id ?? "",
          standardQuantity: line.quantity,
        })),
      });
    }
  });

export const saveMenuSet = (
  menuSetId: string | null,
  input: Schemas["MenuSetInput"]
) =>
  mutate(async () => {
    if (menuSetId) await updateMenuSet(menuSetId, input);
    else await createMenuSet(input);
  });

export const saveService = (
  serviceId: string | null,
  input: Schemas["ServiceInput"]
) =>
  mutate(async () => {
    if (serviceId) await updateService(serviceId, input);
    else await createService(input);
  });

export const saveStaffMember = (
  staffId: string | null,
  input: Schemas["StaffInput"]
) =>
  mutate(async () => {
    if (staffId) await updateStaff(staffId, input);
    else await createStaff(input);
  });
