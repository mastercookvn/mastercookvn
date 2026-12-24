import type { components } from "@/lib/api/schema";

export function submitCheckout(
  checkout: components["schemas"]["CheckoutForm"]
) {
  if (
    checkout.action !== "https://pay-sandbox.sepay.vn/v1/checkout/init" ||
    !checkout.fields
  ) {
    throw new Error("Thông tin cổng thanh toán không hợp lệ.");
  }
  const form = document.createElement("form");
  form.method = "POST";
  form.action = checkout.action;
  form.hidden = true;
  for (const field of checkout.fields) {
    if (!field.name || field.value === undefined) {
      throw new Error("Thông tin thanh toán không đầy đủ.");
    }
    const input = document.createElement("input");
    input.type = "hidden";
    input.name = field.name;
    input.value = field.value;
    form.append(input);
  }
  document.body.append(form);
  try {
    form.requestSubmit();
  } finally {
    form.remove();
  }
}
