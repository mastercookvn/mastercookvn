import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import {
  coursesOf,
  type StorefrontCategory,
  type StorefrontMenuSet,
} from "@/features/menu/lib/storefrontCatalog";

import { MenuSetDetailsDialog } from "./MenuSetDetailsDialog";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }) }));

describe("MenuSetDetailsDialog", () => {
  it("lists every dish of the set under its category when opened", async () => {
    const user = userEvent.setup();
    const categories: StorefrontCategory[] = [
      { id: "appetizer", name: "Khai vị" },
      { id: "main", name: "Món chính" },
    ];
    const set: StorefrontMenuSet = {
      id: "set",
      name: "Set thử",
      description: "",
      price: 700000,
      dishes: [
        {
          id: "goi",
          categoryId: "appetizer",
          name: "Gỏi ngó sen",
          description: "",
          price: 300000,
        },
        {
          id: "ga",
          categoryId: "main",
          name: "Gà hấp lá chanh",
          description: "",
          price: 400000,
        },
      ],
    };
    render(
      <MenuSetDetailsDialog
        set={set}
        courses={coursesOf(set.dishes, categories)}
      />
    );

    await user.click(
      screen.getByRole("button", { name: `Xem ${set.dishes.length} món` })
    );

    const dialog = await screen.findByRole("dialog", { name: set.name });
    for (const dish of set.dishes) {
      expect(dialog).toHaveTextContent(dish.name);
    }
    for (const category of categories) {
      expect(dialog).toHaveTextContent(category.name);
    }
    expect(
      screen.getByRole("button", { name: /Chọn set này/ })
    ).toBeInTheDocument();
  });
});
