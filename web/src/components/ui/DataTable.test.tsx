import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { DataTable } from "./DataTable";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }) }));

describe("DataTable interactions", () => {
  it("keeps the search available when records shrink below the search threshold", () => {
    const { rerender } = render(
      <DataTable columns={["Tên"]} rows={[["A"], ["B"], ["C"], ["D"]]} />
    );
    fireEvent.change(screen.getByRole("searchbox"), { target: { value: "B" } });
    rerender(<DataTable columns={["Tên"]} rows={[["A"], ["B"]]} />);
    fireEvent.change(screen.getByRole("searchbox"), { target: { value: "" } });
    expect(screen.getByText("A")).toBeInTheDocument();
  });

  it("does not activate the row when interacting with a nested control", () => {
    const select = vi.fn();
    const click = vi.fn();
    render(
      <DataTable
        columns={["Tên", "Thao tác"]}
        rows={[
          [
            "A",
            <button key="edit" onClick={click}>
              Sửa
            </button>,
          ],
        ]}
        rowActions={[{ onSelect: select }]}
      />
    );
    const button = screen.getByRole("button", { name: "Sửa" });
    fireEvent.click(button);
    fireEvent.keyDown(button, { key: "Enter" });
    expect(click).toHaveBeenCalledOnce();
    expect(select).not.toHaveBeenCalled();
    const row = screen.getByText("A").closest("tr")!;
    fireEvent.click(screen.getByText("A"));
    fireEvent.keyDown(row, { key: " " });
    expect(select).toHaveBeenCalledTimes(2);
  });
});
