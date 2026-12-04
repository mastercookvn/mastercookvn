import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { SearchPicker } from "./SearchPicker";

describe("SearchPicker keyboard selection", () => {
  const setup = () => {
    const onChange = vi.fn();
    render(
      <SearchPicker
        options={[{ id: "dish", name: "Gà nướng", meta: "", price: 100000 }]}
        selectedIds={[]}
        onChange={onChange}
        label="Món"
        placeholder="Tìm món"
        emptyText="Chưa chọn"
        fallbackIcon={null}
      />
    );
    const input = screen.getByRole("combobox");
    fireEvent.focus(input);
    return { input, onChange };
  };

  it.each([{ isComposing: true }, { keyCode: 229 }])(
    "does not select while confirming an IME candidate: %o",
    (keyboard) => {
      const { input, onChange } = setup();
      fireEvent.keyDown(input, { key: "Enter", ...keyboard });
      expect(onChange).not.toHaveBeenCalled();
      fireEvent.keyDown(input, { key: "Enter" });
      expect(onChange).toHaveBeenCalledWith(["dish"]);
    }
  );

  it("does not select a hidden result after Escape and reopens with ArrowDown", () => {
    const { input, onChange } = setup();
    fireEvent.keyDown(input, { key: "Escape" });
    fireEvent.keyDown(input, { key: "Enter" });
    expect(onChange).not.toHaveBeenCalled();
    fireEvent.keyDown(input, { key: "ArrowDown" });
    expect(screen.getByRole("listbox")).toBeVisible();
    fireEvent.keyDown(input, { key: "Enter" });
    expect(onChange).toHaveBeenCalledWith(["dish"]);
  });
});
