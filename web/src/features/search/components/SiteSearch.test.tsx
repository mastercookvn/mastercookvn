import { fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { SiteSearch } from "./SiteSearch";

const { push } = vi.hoisted(() => ({ push: vi.fn() }));
const scrollIntoView = Object.getOwnPropertyDescriptor(
  Element.prototype,
  "scrollIntoView"
);

vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

describe("SiteSearch keyboard navigation", () => {
  beforeEach(() => {
    push.mockClear();
    vi.stubGlobal(
      "ResizeObserver",
      class {
        observe() {}
        unobserve() {}
        disconnect() {}
      }
    );
    Object.defineProperty(Element.prototype, "scrollIntoView", {
      configurable: true,
      value: vi.fn(),
    });
  });

  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
    if (scrollIntoView)
      Object.defineProperty(
        Element.prototype,
        "scrollIntoView",
        scrollIntoView
      );
    else Reflect.deleteProperty(Element.prototype, "scrollIntoView");
  });

  it.each([{ isComposing: true }, { keyCode: 229 }])(
    "keeps the dialog open during IME confirmation: %o",
    async (keyboard) => {
      render(<SiteSearch />);
      fireEvent.click(screen.getByRole("button", { name: /Tìm kiếm/ }));
      const input = await screen.findByRole("combobox");
      fireEvent.keyDown(input, { key: "Enter", ...keyboard });
      expect(push).not.toHaveBeenCalled();
      expect(screen.getByRole("combobox")).toBeInTheDocument();
      fireEvent.keyDown(input, { key: "Enter" });
      expect(push).toHaveBeenCalledWith("/booking");
    }
  );
});
