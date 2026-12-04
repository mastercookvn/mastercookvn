"use client";

import { Field, fieldMessageId, type FieldProps } from "./Field";
import { Select, type SelectProps } from "./Select";

export function SelectField({
  id,
  label,
  hint,
  error,
  ...props
}: Omit<FieldProps, "children"> & SelectProps & { id: string }) {
  return (
    <Field id={id} label={label} hint={hint} error={error}>
      <Select
        id={id}
        {...props}
        aria-invalid={error ? true : props["aria-invalid"]}
        aria-describedby={
          [props["aria-describedby"], error || hint ? fieldMessageId(id) : null]
            .filter(Boolean)
            .join(" ") || undefined
        }
      />
    </Field>
  );
}
