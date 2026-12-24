import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { describe, expect, it, vi } from "vitest";

import type { Ingredient } from "@/models/inventory";

import { draftRecipeLine, type DraftRecipeLine } from "../../lib/recipeDraft";
import { RecipeTable } from "./RecipeTable";

const ingredient = (name: string, price: number): Ingredient => ({
  id: name,
  name,
  unit: "g",
  price,
  usedIn: "",
});

const INGREDIENTS = [
  ingredient("Bắp cải", 20),
  ingredient("Cá lóc", 160),
  ingredient("Gà ta", 145),
];

describe("RecipeTable", () => {
  const setup = (initial: DraftRecipeLine[], showErrors = false) => {
    const onSubmit = vi.fn((event: React.FormEvent) => event.preventDefault());
    let current = initial;
    function Harness() {
      const [lines, setLines] = useState(initial);
      current = lines;
      return (
        <form onSubmit={onSubmit}>
          <RecipeTable
            lines={lines}
            ingredients={INGREDIENTS}
            showErrors={showErrors}
            onChange={setLines}
          />
          <button type="submit">Lưu</button>
        </form>
      );
    }
    render(<Harness />);
    return { onSubmit, lines: () => current };
  };

  const nameInput = (line = 1) =>
    screen.getByRole("combobox", { name: `Nguyên liệu dòng ${line}` });
  const optionTexts = () =>
    screen.getAllByRole("option").map((option) => option.textContent);

  it("suggests names typed without tone marks, closest start first", async () => {
    setup([draftRecipeLine()]);
    await userEvent.type(nameInput(), "ca");
    expect(optionTexts()).toEqual(["Cá lóc160 đ/gam", "Bắp cải20 đ/gam"]);
  });

  it("filters while a Vietnamese input method is still composing", async () => {
    setup([draftRecipeLine()]);
    fireEvent.compositionStart(nameInput());
    fireEvent.input(nameInput(), { target: { value: "gà" } });
    await waitFor(() => expect(optionTexts()).toEqual(["Gà ta145 đ/gam"]));
  });

  it("picks the highlighted suggestion when leaving with Tab", async () => {
    const { lines } = setup([draftRecipeLine()]);
    await userEvent.type(nameInput(), "loc{Tab}");
    expect(lines()[0].ingredient).toBe("Cá lóc");
    expect(nameInput()).toHaveValue("Cá lóc");
  });

  it("drops text that matches no ingredient", async () => {
    const { lines } = setup([draftRecipeLine()]);
    await userEvent.type(nameInput(), "xyz");
    expect(screen.getByText(/Không có nguyên liệu này/)).toBeVisible();
    await userEvent.click(document.body);
    await waitFor(() => expect(nameInput()).toHaveValue(""));
    expect(lines()[0].ingredient).toBe("");
  });

  it("does not offer an ingredient another line already uses", async () => {
    setup([draftRecipeLine("Gà ta", "100"), draftRecipeLine()]);
    await userEvent.type(nameInput(2), "a");
    expect(optionTexts()).toEqual(["Bắp cải20 đ/gam", "Cá lóc160 đ/gam"]);
  });

  it("picks with Enter, moves to the quantity, then opens the next line", async () => {
    const { lines, onSubmit } = setup([draftRecipeLine()]);
    await userEvent.type(nameInput(), "ca lo{Enter}");
    const quantity = screen.getByRole("textbox", { name: "Lượng dòng 1" });
    await waitFor(() => expect(quantity).toHaveFocus());
    await userEvent.type(quantity, "1,5{Enter}");
    expect(lines()).toMatchObject([
      { ingredient: "Cá lóc", quantity: "1,5" },
      { ingredient: "", quantity: "" },
    ]);
    expect(nameInput(2)).toHaveFocus();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it("reuses the blank line instead of stacking empty ones", () => {
    const { lines } = setup([draftRecipeLine()]);
    fireEvent.click(screen.getByRole("button", { name: "Thêm nguyên liệu" }));
    expect(lines()).toHaveLength(1);
  });

  it("keeps Enter in an empty name box from submitting the form", async () => {
    const { onSubmit } = setup([draftRecipeLine()]);
    await userEvent.type(nameInput(), "{Enter}");
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it("names what is missing in half-filled lines only", () => {
    setup(
      [
        draftRecipeLine("Gà ta", ""),
        draftRecipeLine("", "20"),
        draftRecipeLine(),
      ],
      true
    );
    expect(screen.getByText("Nhập lượng lớn hơn 0")).toBeVisible();
    expect(screen.getByText("Chọn nguyên liệu trong danh sách")).toBeVisible();
  });
});
