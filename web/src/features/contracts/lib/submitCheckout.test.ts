import { afterEach, describe, expect, it, vi } from "vitest";

import { submitCheckout } from "./submitCheckout";

describe("submitCheckout", () => {
  afterEach(() => vi.restoreAllMocks());

  it("submits an ordered native POST form, not a QR image URL", () => {
    const submitted: HTMLFormElement[] = [];
    vi.spyOn(HTMLFormElement.prototype, "requestSubmit").mockImplementation(
      function (this: HTMLFormElement) {
        submitted.push(this);
      }
    );
    submitCheckout({
      action: "https://pay-sandbox.sepay.vn/v1/checkout/init",
      fields: [
        { name: "order_amount", value: "100000" },
        { name: "merchant", value: "TEST" },
        { name: "signature", value: "signed+value=" },
      ],
    });
    expect(submitted[0]?.method).toBe("post");
    expect(submitted[0]?.action).toBe(
      "https://pay-sandbox.sepay.vn/v1/checkout/init"
    );
    expect(Array.from(new FormData(submitted[0]).entries())).toEqual([
      ["order_amount", "100000"],
      ["merchant", "TEST"],
      ["signature", "signed+value="],
    ]);
    expect(document.querySelector("form")).toBeNull();
  });

  it("rejects non-sandbox destinations before submitting", () => {
    const submit = vi.spyOn(HTMLFormElement.prototype, "requestSubmit");
    expect(() =>
      submitCheckout({
        action: "https://vietqr.app/img?amount=100000",
        fields: [],
      })
    ).toThrow();
    expect(submit).not.toHaveBeenCalled();
  });
});
