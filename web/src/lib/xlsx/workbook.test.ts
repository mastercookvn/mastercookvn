import { describe, expect, it } from "vitest";

import { excelFileName } from "./download";
import { buildWorkbook } from "./workbook";

const text = (bytes: Uint8Array) => new TextDecoder().decode(bytes);

describe("buildWorkbook", () => {
  const file = text(
    buildWorkbook({
      title: "Danh sách đơn đặt tiệc",
      subtitle: "Ngày xuất: 24/12/2026",
      columns: ["Khách hàng", "Tổng tiền (đồng)"],
      rows: [["Lan & <Hoa>", 3737000]],
    })
  );

  it("writes the title, header and rows as a zip package", () => {
    expect(file.startsWith("PK")).toBe(true);
    expect(file).toContain("Danh sách đơn đặt tiệc");
    expect(file).toContain("Khách hàng");
  });

  it("escapes text and keeps money as a number", () => {
    expect(file).toContain("Lan &amp; &lt;Hoa&gt;");
    expect(file).toContain("<v>3737000</v>");
  });
});

describe("excelFileName", () => {
  it("keeps Vietnamese and drops characters a file system rejects", () => {
    expect(excelFileName("Phiếu xuất dụng cụ - bữa 10/02/2027")).toBe(
      "Phiếu xuất dụng cụ - bữa 10-02-2027.xlsx"
    );
  });
});
