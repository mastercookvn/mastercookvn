import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";

import { Dialog } from "@/components/ui/Dialog";
import { Select } from "@/components/ui/Select";

import { Surface } from "./Surface";

/** The page left behind stays in the document, hidden and ahead of the new one. */
const renderAfterHiddenPage = (children: React.ReactNode) =>
  render(
    <>
      <div data-surface="workspace" style={{ display: "none" }} />
      <Surface surface="site">{children}</Surface>
    </>
  );

const surfaceOf = (element: HTMLElement) =>
  element.closest("[data-surface]")?.getAttribute("data-surface");

describe("Surface popups", () => {
  it("opens a select in the surface that holds it", async () => {
    renderAfterHiddenPage(<Select aria-label="Loại" options={["A", "B"]} />);

    await userEvent.click(screen.getByRole("combobox", { name: "Loại" }));

    expect(surfaceOf(await screen.findByRole("listbox"))).toBe("site");
  });

  it("opens a dialog that starts open in the surface that holds it", async () => {
    renderAfterHiddenPage(
      <Dialog
        open
        onOpenChange={() => {}}
        title="Xác nhận"
        confirmLabel="Đồng ý"
        onConfirm={() => {}}
      >
        Nội dung
      </Dialog>
    );

    await waitFor(() =>
      expect(surfaceOf(screen.getByRole("dialog"))).toBe("site")
    );
  });
});
