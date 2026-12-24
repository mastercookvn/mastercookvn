import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { OnBehalfOrderForm } from "./OnBehalfOrderForm";

describe("OnBehalfOrderForm", () => {
  it("asks for meal hours and table counts instead of waves or trays", () => {
    render(<OnBehalfOrderForm formId="behalf" onSaved={vi.fn()} />);

    expect(screen.getByLabelText("Số bàn ăn")).toHaveValue("10");
    expect(screen.getByLabelText("Số bàn bày cùng lúc")).toHaveValue("10");
    expect(screen.queryByText("Đặt mâm")).not.toBeInTheDocument();
  });

  it("lets staff pick dishes one by one instead of a set", () => {
    render(<OnBehalfOrderForm formId="behalf" onSaved={vi.fn()} />);

    fireEvent.click(screen.getByRole("button", { name: "Tự chọn món" }));

    expect(
      screen.getByRole("combobox", { name: "Tìm món để thêm vào thực đơn" })
    ).toBeInTheDocument();
  });

  it("shows a wrong phone or name as soon as it is typed and does not save", async () => {
    const user = userEvent.setup();
    const onSaved = vi.fn();
    render(<OnBehalfOrderForm formId="behalf" onSaved={onSaved} />);

    const phone = screen.getByLabelText("Số điện thoại");
    await user.type(phone, "0903 12a");
    expect(
      await screen.findByText("Số điện thoại chỉ gồm chữ số.")
    ).toBeInTheDocument();

    const name = screen.getByLabelText("Họ tên");
    await user.type(name, "Đức 9");
    expect(
      await screen.findByText("Họ tên chỉ gồm chữ cái và khoảng trắng.")
    ).toBeInTheDocument();

    fireEvent.submit(phone.closest("form") as HTMLFormElement);
    expect(onSaved).not.toHaveBeenCalled();
  });
});
