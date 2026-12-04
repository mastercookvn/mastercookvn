import { apiRequest, HTTP_METHOD } from "./client";
import type { BodyOf, QueryOf, ResultOf } from "./operations";

// UC-DM-01..04: dish categories, dishes, recipes, menu sets, ingredients and services.

export const listDishCategories = (query: QueryOf<"categories"> = {}) =>
  apiRequest<ResultOf<"categories">>({
    method: HTTP_METHOD.Get,
    path: "/dish-categories",
    query,
  });

export const createDishCategory = (body: BodyOf<"createCategory">) =>
  apiRequest<ResultOf<"createCategory">>({
    method: HTTP_METHOD.Post,
    path: "/dish-categories",
    body,
  });

export const updateDishCategory = (
  categoryId: string,
  body: BodyOf<"updateCategory">
) =>
  apiRequest<ResultOf<"updateCategory">>({
    method: HTTP_METHOD.Put,
    path: `/dish-categories/${categoryId}`,
    body,
  });

export const listDishes = (query: QueryOf<"dishes"> = {}) =>
  apiRequest<ResultOf<"dishes">>({
    method: HTTP_METHOD.Get,
    path: "/dishes",
    query,
  });

export const getDish = (dishId: string) =>
  apiRequest<ResultOf<"dish">>({
    method: HTTP_METHOD.Get,
    path: `/dishes/${dishId}`,
  });

export const createDish = (body: BodyOf<"createDish">) =>
  apiRequest<ResultOf<"createDish">>({
    method: HTTP_METHOD.Post,
    path: "/dishes",
    body,
  });

export const updateDish = (dishId: string, body: BodyOf<"updateDish">) =>
  apiRequest<ResultOf<"updateDish">>({
    method: HTTP_METHOD.Put,
    path: `/dishes/${dishId}`,
    body,
  });

export const getRecipe = (dishId: string) =>
  apiRequest<ResultOf<"recipe">>({
    method: HTTP_METHOD.Get,
    path: `/dishes/${dishId}/recipe`,
  });

export const updateRecipe = (dishId: string, body: BodyOf<"updateRecipe">) =>
  apiRequest<ResultOf<"updateRecipe">>({
    method: HTTP_METHOD.Put,
    path: `/dishes/${dishId}/recipe`,
    body,
  });

export const listMenuSets = (query: QueryOf<"menuSets"> = {}) =>
  apiRequest<ResultOf<"menuSets">>({
    method: HTTP_METHOD.Get,
    path: "/menu-sets",
    query,
  });

export const getMenuSet = (menuSetId: string) =>
  apiRequest<ResultOf<"menuSet">>({
    method: HTTP_METHOD.Get,
    path: `/menu-sets/${menuSetId}`,
  });

export const createMenuSet = (body: BodyOf<"createMenuSet">) =>
  apiRequest<ResultOf<"createMenuSet">>({
    method: HTTP_METHOD.Post,
    path: "/menu-sets",
    body,
  });

export const updateMenuSet = (
  menuSetId: string,
  body: BodyOf<"updateMenuSet">
) =>
  apiRequest<ResultOf<"updateMenuSet">>({
    method: HTTP_METHOD.Put,
    path: `/menu-sets/${menuSetId}`,
    body,
  });

export const listIngredients = (query: QueryOf<"ingredients"> = {}) =>
  apiRequest<ResultOf<"ingredients">>({
    method: HTTP_METHOD.Get,
    path: "/ingredients",
    query,
  });

export const createIngredient = (body: BodyOf<"createIngredient">) =>
  apiRequest<ResultOf<"createIngredient">>({
    method: HTTP_METHOD.Post,
    path: "/ingredients",
    body,
  });

export const updateIngredient = (
  ingredientId: string,
  body: BodyOf<"updateIngredient">
) =>
  apiRequest<ResultOf<"updateIngredient">>({
    method: HTTP_METHOD.Put,
    path: `/ingredients/${ingredientId}`,
    body,
  });

export const listAffectedDishes = (
  ingredientId: string,
  query: QueryOf<"affectedDishes"> = {}
) =>
  apiRequest<ResultOf<"affectedDishes">>({
    method: HTTP_METHOD.Get,
    path: `/ingredients/${ingredientId}/affected-dishes`,
    query,
  });

export const listServices = (query: QueryOf<"services"> = {}) =>
  apiRequest<ResultOf<"services">>({
    method: HTTP_METHOD.Get,
    path: "/services",
    query,
  });

export const createService = (body: BodyOf<"createService">) =>
  apiRequest<ResultOf<"createService">>({
    method: HTTP_METHOD.Post,
    path: "/services",
    body,
  });

export const updateService = (
  serviceId: string,
  body: BodyOf<"updateService">
) =>
  apiRequest<ResultOf<"updateService">>({
    method: HTTP_METHOD.Put,
    path: `/services/${serviceId}`,
    body,
  });
