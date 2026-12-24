import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { DataTable } from "./DataTable";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn() }),
}));

const rows = Array.from({ length: 23 }, (_, index) => [`Món ${index + 1}`]);

describe("DataTable pagination", () => {
  it("shows ten rows and moves between pages", () => {
    render(<DataTable columns={["Tên"]} rows={rows} />);
    expect(screen.getByText("Món 10")).toBeInTheDocument();
    expect(screen.queryByText("Món 11")).not.toBeInTheDocument();
    expect(screen.getByText("1–10 trong 23")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Trang sau" }));
    fireEvent.click(screen.getByRole("button", { name: "Trang sau" }));
    expect(screen.getByText("Món 23")).toBeInTheDocument();
    expect(screen.getByText("Trang 3 / 3")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Trang sau" })).toBeDisabled();
  });

  it("goes back to the first page when the search changes", () => {
    render(<DataTable columns={["Tên"]} rows={rows} />);
    fireEvent.click(screen.getByRole("button", { name: "Trang sau" }));
    fireEvent.change(screen.getByRole("searchbox"), {
      target: { value: "Món 2" },
    });
    expect(screen.getByText("Món 2")).toBeInTheDocument();
    expect(screen.queryByRole("navigation")).not.toBeInTheDocument();
  });

  it("leads to a row to correct on another page", () => {
    render(
      <DataTable
        columns={["Tên"]}
        rows={rows}
        rowProblems={rows.map((_, index) => index === 14)}
      />
    );
    fireEvent.click(screen.getByRole("button", { name: "Đến trang 2 để sửa" }));
    expect(screen.getByText("Món 15")).toBeInTheDocument();
    expect(screen.queryByText(/Cần sửa ở trang/)).not.toBeInTheDocument();
  });

  it("has no page controls for a short list", () => {
    render(<DataTable columns={["Tên"]} rows={rows.slice(0, 10)} />);
    expect(screen.queryByRole("navigation")).not.toBeInTheDocument();
  });
});
