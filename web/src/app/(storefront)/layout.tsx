import { BackendClock } from "@/components/layout/BackendClock";
import { SiteFooter } from "@/components/layout/site/SiteFooter";
import { SiteNavbar } from "@/components/layout/site/SiteNavbar";
import { ToastProvider } from "@/components/ui/Toast";

export default function StorefrontLayout({ children }: LayoutProps<"/">) {
  return (
    <div data-surface="site">
      <BackendClock />
      <ToastProvider>
        <SiteNavbar />
        <main>{children}</main>
        <SiteFooter />
      </ToastProvider>
    </div>
  );
}
