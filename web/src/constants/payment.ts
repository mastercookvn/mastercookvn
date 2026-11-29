export const PAYMENT_METHOD = {
  Cash: "CASH",
  BankTransfer: "BANK_TRANSFER",
  Online: "ONLINE",
} as const;
export type PaymentMethod =
  (typeof PAYMENT_METHOD)[keyof typeof PAYMENT_METHOD];
export const PAYMENT_METHOD_LABEL: Record<PaymentMethod, string> = {
  [PAYMENT_METHOD.Cash]: "Tiền mặt",
  [PAYMENT_METHOD.BankTransfer]: "Chuyển khoản",
  [PAYMENT_METHOD.Online]: "QR trực tuyến",
};
/** Methods staff record by hand; online payments only arrive from the payment service. */
export const PAYMENT_METHOD_OPTIONS = [
  PAYMENT_METHOD.Cash,
  PAYMENT_METHOD.BankTransfer,
].map((value) => ({ value, label: PAYMENT_METHOD_LABEL[value] }));
