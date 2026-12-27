import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { createIngredient, updateIngredient } from "@/lib/api/catalog";

import type { IngredientView } from "../../lib/useInventory";
import { IngredientForm } from "./IngredientForm";

vi.mock("@/lib/api/catalog", () => ({
  createIngredient: vi.fn(),
  updateIngredient: vi.fn(),
}));

const ingredient = (name: string, standardUnit: string): IngredientView => ({
  id: name,
  name,
  standardUnit,
  currentPrice: 100,
  active: true,
});

const stored = [ingredient("Gạo", "g"), ingredient("Sả", "Nhánh")];

function renderForm(editing: IngredientView | null = null) {
  render(
    <>
      <IngredientForm
        formId="ingredient"
        ingredient={editing}
        ingredients={editing ? [editing, ...stored] : stored}
        onSaved={() => {}}
      />
      <button type="submit" form="ingredient">
        Lưu
      </button>
    </>
  );
  return userEvent.setup();
}

const unitInput = () => screen.getByRole("combobox", { name: "Đơn vị chuẩn" });

async function addWithUnit(unit: string) {
  const user = renderForm();
  await user.type(screen.getByLabelText("Tên nguyên liệu"), "Muối");
  await user.type(screen.getByLabelText("Giá hiện hành (đ / đơn vị)"), "20");
  if (unit) await user.type(unitInput(), unit);
  // Leaving the field closes the suggestions, which hide the rest of the page.
  await user.tab();
  await user.click(screen.getByRole("button", { name: "Lưu" }));
}

describe("IngredientForm unit", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it.each([
    ["gam", "g"],
    ["Kg", "kg"],
    ["mililít", "ml"],
    ["nhánh", "Nhánh"],
    ["  chai  ", "chai"],
  ])("saves the typed unit %s as %s", async (typed, saved) => {
    await addWithUnit(typed);

    await waitFor(() =>
      expect(createIngredient).toHaveBeenCalledWith(
        expect.objectContaining({ standardUnit: saved })
      )
    );
  });

  it("does not save without a unit", async () => {
    await addWithUnit("");

    expect(
      await screen.findByText("Vui lòng nhập đơn vị chuẩn.")
    ).toBeInTheDocument();
    expect(createIngredient).not.toHaveBeenCalled();
  });

  it("suggests the units in use and the common ones", async () => {
    const user = renderForm();

    await user.click(
      screen.getByRole("button", { name: "Mở danh sách: Đơn vị chuẩn" })
    );

    const names = (await screen.findAllByRole("option")).map(
      (option) => option.textContent
    );
    expect(names).toEqual(
      expect.arrayContaining(["gam", "Nhánh", "kilôgam", "cái"])
    );
    expect(new Set(names).size).toBe(names.length);
  });

  it("saves a suggestion picked from the list", async () => {
    const user = renderForm();
    await user.type(screen.getByLabelText("Tên nguyên liệu"), "Muối");
    await user.type(screen.getByLabelText("Giá hiện hành (đ / đơn vị)"), "20");

    await user.type(unitInput(), "kilo");
    await user.click(await screen.findByRole("option", { name: "kilôgam" }));
    await user.click(screen.getByRole("button", { name: "Lưu" }));

    await waitFor(() =>
      expect(createIngredient).toHaveBeenCalledWith(
        expect.objectContaining({ standardUnit: "kg" })
      )
    );
  });

  it("keeps the stored spelling when the unit is left alone", async () => {
    const user = renderForm(ingredient("Nước mắm", "lít"));

    await user.click(screen.getByRole("button", { name: "Lưu" }));

    await waitFor(() =>
      expect(updateIngredient).toHaveBeenCalledWith(
        "Nước mắm",
        expect.objectContaining({ standardUnit: "lít" })
      )
    );
  });
});
