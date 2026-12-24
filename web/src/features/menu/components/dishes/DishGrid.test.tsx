import { act, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { SITE_ANCHOR } from "@/constants/siteAnchors";
import { spotlight } from "@/lib/spotlight";

import { DishGrid } from "./DishGrid";

const categories = [{ id: "c", name: "Món chính" }];
const dishes = Array.from({ length: 29 }, (_, index) => ({
  id: `d${index + 1}`,
  categoryId: "c",
  name: `Món số ${index + 1}`,
  description: "",
  price: 150000,
}));

describe("DishGrid", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("turns to the page of the dish picked in the site search", async () => {
    vi.stubGlobal("matchMedia", () => ({ matches: true }));
    vi.stubGlobal(
      "IntersectionObserver",
      class {
        observe() {}
        unobserve() {}
        disconnect() {}
      }
    );
    Element.prototype.scrollIntoView = vi.fn();
    render(
      <DishGrid
        categories={categories}
        dishes={dishes}
        query=""
        categoryId={null}
        onCategoryChange={() => {}}
        onClearQuery={() => {}}
      />
    );
    expect(screen.queryByText("Món số 25")).not.toBeInTheDocument();

    act(() => spotlight(SITE_ANCHOR.dish("d25")));

    expect(await screen.findByText("Món số 25")).toBeInTheDocument();
    expect(screen.getByText("Trang 3 / 3")).toBeInTheDocument();
  });
});
