import { ADDENDUM_STATUS, MEAL_STATUS } from "@/constants/statuses";
import { formatInstantDate } from "@/lib/backend/rules";
import type { MealDish } from "@/lib/backend/types";
import { formatMoney } from "@/lib/format";

import { mealLabel, type ContractView } from "../../lib/contractView";

const namesMissingFrom = (dishes: MealDish[], others: MealDish[]) =>
  dishes
    .filter((dish) => !others.some((other) => other.dishId === dish.dishId))
    .map((dish) => dish.name)
    .join(", ");

/** Applied addenda and cancelled meals, listed after the signed contract. */
export function ContractChanges({ view }: { view: ContractView }) {
  const addenda = view.addenda.filter(
    (addendum) => addendum.status === ADDENDUM_STATUS.Applied
  );
  const cancelled = view.meals.filter(
    (meal) => meal.status === MEAL_STATUS.Cancelled
  );
  if (!addenda.length && !cancelled.length) return null;

  return (
    <section className="contract-doc-article">
      <h2>Thay đổi sau khi phát hành</h2>
      {addenda.map((addendum) => {
        const meal = view.meals.find((item) => item.id === addendum.mealId);
        const { before, after } = addendum;
        const removed = namesMissingFrom(before.dishes, after.dishes);
        const added = namesMissingFrom(after.dishes, before.dishes);
        return (
          <p key={addendum.id}>
            <b>Phụ lục {addendum.number}</b> lập ngày{" "}
            {formatInstantDate(addendum.createdAt)}
            {meal ? `, ${mealLabel(meal)}` : ""}: số bàn ăn{" "}
            {before.servingTables} → {after.servingTables}
            {removed ? `; bỏ món ${removed}` : ""}
            {added ? `; thay bằng ${added}` : ""}; giá trị bữa{" "}
            {formatMoney(before.total)} → {formatMoney(after.total)}
            {addendum.extraDeposit
              ? `; cọc bổ sung ${formatMoney(addendum.extraDeposit)}`
              : ""}
            .
          </p>
        );
      })}
      {cancelled.map((meal) => (
        <p key={meal.id}>
          <b>Bữa đã hủy:</b> {mealLabel(meal)}.
        </p>
      ))}
    </section>
  );
}
