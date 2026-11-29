import type { Metadata } from "next";

import { AccountPage } from "@/features/account/pages/AccountPage";

export const metadata: Metadata = { title: "Tài khoản" };

export default function Page() {
  return <AccountPage />;
}
