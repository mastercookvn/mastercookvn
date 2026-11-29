import { z } from "zod";

import { personNameSchema, phoneSchema } from "@/lib/validation";

/** UC-DT-02 1a: staff enter the customer's name and normalized phone. */
export const onBehalfSchema = z.object({
  customerPhone: phoneSchema,
  customerName: personNameSchema,
  note: z.string(),
});

export type OnBehalfFields = z.input<typeof onBehalfSchema>;
