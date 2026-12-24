import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

const refresh = vi.hoisted(() => vi.fn().mockResolvedValue(undefined));
vi.mock("@/lib/remote/sync", () => ({ refreshRemote: refresh }));
vi.mock("next/navigation", () => ({
  usePathname: () => "/contracts/HD-1/document",
}));

const { default: Layout } = await import("./layout");

describe("contract document layout", () => {
  // The export opens in a new tab, where nothing else has loaded the records.
  it("loads the records from the API", () => {
    render(
      <Layout params={Promise.resolve({})}>
        <p>Nội dung</p>
      </Layout>
    );
    expect(screen.getByText("Nội dung")).toBeInTheDocument();
    expect(refresh).toHaveBeenCalled();
  });
});
