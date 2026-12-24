import type { Metadata } from "next";

import { PaymentReturnPage } from "@/features/contracts/pages/PaymentReturnPage";

export const metadata: Metadata = { title: "Kết quả thanh toán" };

export default function Page() {
  return <PaymentReturnPage />;
}
