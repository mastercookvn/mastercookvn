import { describe, expect, it } from "vitest";

import { firstFieldErrors, loginSchema, registerSchema } from "./schemas";

describe("loginSchema", () => {
  it("accepts any common way of writing a Vietnamese mobile", () => {
    expect(
      loginSchema.parse({ phone: "+84 903.123.456", password: "x" }).phone
    ).toBe("0903123456");
  });

  it("explains a bad phone and an empty password per field", () => {
    const result = loginSchema.safeParse({ phone: "12345", password: "" });
    expect(result.success).toBe(false);
    expect(result.error && firstFieldErrors(result.error)).toEqual({
      phone: "Số di động gồm 10 số, bắt đầu bằng 03, 05, 07, 08, 09.",
      password: "Vui lòng nhập mật khẩu.",
    });
  });
});

describe("new passwords", () => {
  it("needs eight characters and a matching confirmation", () => {
    const short = registerSchema.safeParse({
      name: "Mai",
      phone: "0903123456",
      password: "abc",
      confirmPassword: "abc",
    });
    expect(short.error && firstFieldErrors(short.error).password).toBe(
      "Mật khẩu cần ít nhất 8 ký tự."
    );

    const mismatch = registerSchema.safeParse({
      name: "Mai",
      phone: "0903123456",
      password: "matkhaumau",
      confirmPassword: "matkhaumoi",
    });
    expect(
      mismatch.error && firstFieldErrors(mismatch.error).confirmPassword
    ).toBe("Mật khẩu nhập lại không khớp.");
  });

  it("counts characters by code point and caps the UTF-8 size like Spring", () => {
    const parse = (password: string) =>
      registerSchema.safeParse({
        name: "Mai",
        phone: "0903123456",
        password,
        confirmPassword: password,
      });

    expect(parse("😀😀😀😀").success).toBe(false);
    expect(parse("ê".repeat(36)).success).toBe(true);

    const tooLong = parse("ê".repeat(37));
    expect(tooLong.error && firstFieldErrors(tooLong.error).password).toBe(
      "Mật khẩu quá dài."
    );
  });
});
