import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { MenuSetForm } from "./MenuSetForm";
import type { CatalogDish, MenuSet } from "@/models/catalog";

const store = vi.hoisted(() => ({
  dishes: [] as CatalogDish[],
  menuSets: [] as MenuSet[],
  update: vi.fn(),
}));
vi.mock("@/lib/demoStore", () => ({
  useDemoState: (select: (state: typeof store) => unknown) => select(store),
  readDemoState: () => store,
  updateDemoState: (next: unknown) => store.update(next),
}));

describe("MenuSetForm", () => {
  beforeEach(() => {
    store.update.mockClear();
    store.dishes = [1, 2, 3].map((id) => ({
      id: `dish-${id}`,
      name: `Món ${id}`,
      category: "main",
      active: id !== 3,
      price: 100000,
      description: "",
    }));
    store.menuSets = ["set-2", "set-3"].map((id) => ({
      id,
      name: id,
      dishIds: store.dishes.map((dish) => dish.id),
      imageDishId: "dish-1",
      description: "",
      suitableFor: "",
    }));
  });

  it("shows selected inactive dishes and includes them in the displayed price", () => {
    render(
      <MenuSetForm formId="set" set={store.menuSets[0]} onSaved={vi.fn()} />
    );
    expect(
      screen.getByRole("button", { name: "Bỏ Món 3" })
    ).toBeInTheDocument();
    expect(screen.getByText(/300\.000/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Bỏ Món 3" }));
    expect(screen.queryByText("Món 3")).not.toBeInTheDocument();
  });
  it("creates a unique id after older sets have been deleted", async () => {
    store.dishes[2].active = true;
    const { container } = render(
      <MenuSetForm formId="set" set={null} onSaved={vi.fn()} />
    );
    fireEvent.change(screen.getByLabelText("Tên set"), {
      target: { value: "Set mới" },
    });
    const search = screen.getByRole("combobox");
    fireEvent.focus(search);
    for (let index = 0; index < 3; index++)
      fireEvent.keyDown(search, { key: "Enter" });
    fireEvent.submit(container.querySelector("form")!);
    await waitFor(() => expect(store.update).toHaveBeenCalledOnce());
    const saved = store.update.mock.calls[0][0].menuSets;
    expect(new Set(saved.map((set: MenuSet) => set.id)).size).toBe(
      saved.length
    );
  });
});
