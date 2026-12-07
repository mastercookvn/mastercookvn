import { Suspense } from "react";

import { Tabs } from "@/components/ui/Tabs";

import { LoginForm } from "./LoginForm";
import { RegisterForm } from "./RegisterForm";

const ITEMS = [
  { value: "login", label: "Đăng nhập" },
  { value: "register", label: "Tạo tài khoản" },
];

export function AuthTabs() {
  return (
    <Tabs
      items={ITEMS}
      panelClassName="tab-panel flex flex-col gap-[18px]"
      panels={{
        login: (
          <Suspense fallback={null}>
            <LoginForm />
          </Suspense>
        ),
        register: <RegisterForm />,
      }}
    />
  );
}
