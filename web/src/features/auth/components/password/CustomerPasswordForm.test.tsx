import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { ApiError } from "@/lib/api/error";

const mocks = vi.hoisted(() => ({
  changePassword: vi.fn(),
  forgetAccessToken: vi.fn(),
  endSessionAfterPasswordChange: vi.fn(),
}));

vi.mock("@/lib/api/accounts", () => ({
  changePassword: mocks.changePassword,
}));
vi.mock("@/lib/api/client", () => ({
  forgetAccessToken: mocks.forgetAccessToken,
}));
vi.mock("../../actions", () => ({
  endSessionAfterPasswordChange: mocks.endSessionAfterPasswordChange,
}));

const { CustomerPasswordForm } = await import("./CustomerPasswordForm");

function fillAndSubmit(current: string, next: string, confirmation = next) {
  fireEvent.change(screen.getByLabelText("Mật khẩu hiện tại"), {
    target: { value: current },
  });
  fireEvent.change(screen.getByLabelText("Mật khẩu mới"), {
    target: { value: next },
  });
  fireEvent.change(screen.getByLabelText("Nhập lại mật khẩu mới"), {
    target: { value: confirmation },
  });
  fireEvent.click(screen.getByRole("button", { name: "Lưu mật khẩu" }));
}

describe("CustomerPasswordForm", () => {
  beforeEach(() => vi.clearAllMocks());

  it("changes the password in Spring, then signs in again on the account page", async () => {
    mocks.changePassword.mockResolvedValue(undefined);
    render(<CustomerPasswordForm actions={null} />);

    fillAndSubmit("matkhaucu", "matkhaumoi");

    await waitFor(() =>
      expect(mocks.endSessionAfterPasswordChange).toHaveBeenCalledWith(
        "/account"
      )
    );
    expect(mocks.changePassword).toHaveBeenCalledWith({
      currentPassword: "matkhaucu",
      newPassword: "matkhaumoi",
    });
    expect(mocks.forgetAccessToken).toHaveBeenCalled();
  });

  it("shows a wrong current password under its input and keeps the login", async () => {
    mocks.changePassword.mockRejectedValue(
      new ApiError(400, {
        code: "CURRENT_PASSWORD_MISMATCH",
        detail: "Mật khẩu hiện tại không đúng.",
      })
    );
    render(<CustomerPasswordForm actions={null} />);

    fillAndSubmit("sai-mat-khau", "matkhaumoi");

    expect(
      await screen.findByText("Mật khẩu hiện tại không đúng.")
    ).toBeInTheDocument();
    expect(mocks.endSessionAfterPasswordChange).not.toHaveBeenCalled();
    expect(mocks.forgetAccessToken).not.toHaveBeenCalled();
  });

  it("does not call Spring while the form is invalid", async () => {
    render(<CustomerPasswordForm actions={null} />);

    fillAndSubmit("matkhaucu", "ngan");

    expect(
      await screen.findByText("Mật khẩu cần ít nhất 8 ký tự.")
    ).toBeInTheDocument();
    expect(mocks.changePassword).not.toHaveBeenCalled();
  });

  it("tells the user to sign in again when only the local sign-out fails", async () => {
    mocks.changePassword.mockResolvedValue(undefined);
    mocks.endSessionAfterPasswordChange.mockRejectedValue(
      new TypeError("Failed to fetch")
    );
    const consoleError = vi
      .spyOn(console, "error")
      .mockImplementation(() => undefined);
    render(<CustomerPasswordForm actions={null} />);

    fillAndSubmit("matkhaucu", "matkhaumoi");

    expect(
      await screen.findByText(/Đã đổi mật khẩu nhưng chưa đăng xuất được/)
    ).toBeInTheDocument();
    expect(consoleError).toHaveBeenCalled();
    consoleError.mockRestore();
  });
});
