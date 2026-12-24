import { act, fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { ApiError, apiErrorMessage } from "@/lib/api/error";
import { notifyApiError, notifyError } from "@/lib/errorNotices";

import { ErrorNotices } from "./ErrorNotices";

const rejected = new ApiError(
  400,
  {
    detail: "Dữ liệu đầu vào không hợp lệ.",
    errors: [
      { field: "meals[0].servingTables", message: "must be greater than 0" },
    ],
  },
  "http://api.test/api/v1/orders/1/acceptance"
);

describe("apiErrorMessage", () => {
  it("names each rejected field in Vietnamese", () => {
    expect(apiErrorMessage(rejected)).toBe(
      "Dữ liệu đầu vào không hợp lệ.\n• Bữa 1 · Số bàn ăn: phải lớn hơn 0"
    );
  });

  it("replaces Spring's English answers", () => {
    const error = new ApiError(400, { detail: "Failed to read request" });
    expect(apiErrorMessage(error)).toBe("Yêu cầu không hợp lệ.");
  });
});

describe("ErrorNotices", () => {
  it("shows one card that says where the error is, until it is closed", async () => {
    render(<ErrorNotices />);
    act(() => {
      notifyApiError(rejected);
      // The screen repeats the same failure after the API client reported it.
      notifyError(apiErrorMessage(rejected));
    });

    expect(
      await screen.findAllByText("Lỗi ở mục Phát hành hợp đồng")
    ).not.toHaveLength(0);
    const closers = screen.getAllByLabelText("Đóng thông báo lỗi");
    expect(closers).toHaveLength(1);
    fireEvent.click(closers[0]);
    expect(screen.queryByLabelText("Đóng thông báo lỗi")).toBeNull();
  });
});
