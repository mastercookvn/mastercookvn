import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { Tabs } from "./Tabs";

const setValue = vi.hoisted(() => vi.fn());
vi.mock("@/hooks/useQueryParam", () => ({
  useQueryParam: () => ["first", setValue],
}));

describe("Tabs", () => {
  it("supports manual keyboard activation without changing history on focus", () => {
    render(
      <Tabs
        items={[
          { value: "first", label: "Một" },
          { value: "second", label: "Hai" },
        ]}
        panels={{ first: "Nội dung", second: "Khác" }}
      />
    );
    const first = screen.getByRole("tab", { name: "Một" });
    const second = screen.getByRole("tab", { name: "Hai" });
    first.focus();
    fireEvent.keyDown(first, { key: "ArrowRight" });
    expect(second).toHaveFocus();
    expect(setValue).not.toHaveBeenCalled();
    fireEvent.click(second);
    expect(setValue).toHaveBeenCalledWith("second");
    fireEvent.keyDown(second, { key: "Home" });
    expect(first).toHaveFocus();
    fireEvent.keyDown(first, { key: "End" });
    expect(second).toHaveFocus();
    expect(screen.getByRole("tabpanel")).toHaveAccessibleName("Một");
    expect(first).toHaveAttribute("tabindex", "0");
    expect(second).toHaveAttribute("tabindex", "-1");
  });

  it("renders safely when no tabs are available", () => {
    const { container } = render(<Tabs items={[]} panels={{}} />);
    expect(container).toBeEmptyDOMElement();
  });
});
