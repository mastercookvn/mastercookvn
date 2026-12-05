import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { EquipmentPurchaseForm } from "./EquipmentPurchaseForm";

vi.mock("@/lib/demoStore", () => ({
  useDemoState: (select: (state: { equipment: never[] }) => unknown) =>
    select({ equipment: [] }),
}));

describe("EquipmentPurchaseForm", () => {
  it("opens with an empty catalog and reports the missing line on submit", async () => {
    const onSaved = vi.fn();
    const { container } = render(
      <EquipmentPurchaseForm
        formId="purchase"
        fillShortfall={false}
        onSaved={onSaved}
      />
    );
    expect(screen.getByRole("button", { name: "Thêm dòng" })).toBeDisabled();
    fireEvent.change(screen.getByLabelText("Ngày nhập"), {
      target: { value: "05/12/2026" },
    });
    fireEvent.change(screen.getByLabelText("Nhà cung cấp"), {
      target: { value: "Nhà cung cấp" },
    });
    fireEvent.submit(container.querySelector("form")!);
    await waitFor(() =>
      expect(screen.getByRole("alert")).toHaveTextContent(
        "Thêm ít nhất một dòng dụng cụ."
      )
    );
    expect(onSaved).not.toHaveBeenCalled();
  });
});
