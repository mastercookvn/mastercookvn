import type { Metadata } from "next";

import { BookingPage } from "@/features/booking/pages/BookingPage";

export const metadata: Metadata = { title: "Đặt tiệc" };

export default function Page() {
  return <BookingPage />;
}
