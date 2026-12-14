import { z } from "zod";

import { personNameSchema, phoneSchema } from "@/lib/validation";

/** Mirrors AccountIdentityPolicy in the backend: code points, not UTF-16 units. */
export const PASSWORD_MIN_LENGTH = 8;

/** Mirrors AccountIdentityPolicy.MAXIMUM_PASSWORD_BYTES (bcrypt reads at most 72 bytes). */
const PASSWORD_MAX_UTF8_BYTES = 72;

export const newPasswordSchema = z
  .string()
  .refine(
    (value) => [...value].length >= PASSWORD_MIN_LENGTH,
    `Mật khẩu cần ít nhất ${PASSWORD_MIN_LENGTH} ký tự.`
  )
  .refine(
    (value) =>
      new TextEncoder().encode(value).length <= PASSWORD_MAX_UTF8_BYTES,
    "Mật khẩu quá dài."
  );

export const loginSchema = z.object({
  phone: phoneSchema,
  password: z.string().min(1, "Vui lòng nhập mật khẩu."),
});

export const registerSchema = z
  .object({
    name: personNameSchema,
    phone: phoneSchema,
    password: newPasswordSchema,
    confirmPassword: z.string(),
  })
  .refine((data) => data.password === data.confirmPassword, {
    path: ["confirmPassword"],
    message: "Mật khẩu nhập lại không khớp.",
  });

/** Field names match Spring's ChangePassword so its violations land under the right inputs. */
export const changePasswordSchema = z
  .object({
    currentPassword: z.string().min(1, "Vui lòng nhập mật khẩu hiện tại."),
    newPassword: newPasswordSchema,
    confirmPassword: z.string(),
  })
  .refine((data) => data.newPassword === data.confirmPassword, {
    path: ["confirmPassword"],
    message: "Mật khẩu nhập lại không khớp.",
  })
  .refine((data) => data.newPassword !== data.currentPassword, {
    path: ["newPassword"],
    message: "Mật khẩu mới phải khác mật khẩu hiện tại.",
  });

export type FieldErrors = Partial<Record<string, string>>;

/** First message per field, ready to show under each input. */
export function firstFieldErrors(error: z.ZodError): FieldErrors {
  return Object.fromEntries(
    Object.entries(z.flattenError(error).fieldErrors).map(
      ([field, messages]) => [field, (messages as string[] | undefined)?.[0]]
    )
  );
}
