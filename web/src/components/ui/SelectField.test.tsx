import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { SelectField } from "./SelectField";

describe("SelectField validation", () => {
  it("associates its error with the select trigger and clears invalid state", () => {
    const { rerender } = render(
      <SelectField
        id="category"
        label="Loại"
        options={["A"]}
        error="Chọn loại"
      />
    );
    expect(screen.getByRole("combobox", { name: "Loại" })).toHaveAttribute(
      "aria-invalid",
      "true"
    );
    expect(screen.getByRole("combobox")).toHaveAccessibleDescription(
      "Chọn loại"
    );
    expect(screen.getByRole("combobox")).toHaveClass("has-error");
    rerender(
      <SelectField
        id="category"
        label="Loại"
        options={["A"]}
        hint="Chọn một loại"
      />
    );
    expect(screen.getByRole("combobox")).not.toHaveAttribute(
      "aria-invalid",
      "true"
    );
    expect(screen.getByRole("combobox")).toHaveAccessibleDescription(
      "Chọn một loại"
    );
  });
});
