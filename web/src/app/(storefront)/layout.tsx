import { RemoteSync } from "@/components/layout/RemoteSync";
import { HashSpotlight } from "@/components/layout/site/HashSpotlight";
import { SiteFooter } from "@/components/layout/site/SiteFooter";
import { SiteNavbar } from "@/components/layout/site/SiteNavbar";
import { ToastProvider } from "@/components/ui/Toast";

export default function StorefrontLayout({ children }: LayoutProps<"/">) {
  return (
    <div data-surface="site">
      <RemoteSync />
      <HashSpotlight />
      <ToastProvider>
        <SiteNavbar />
        <main>{children}</main>
        <SiteFooter />
      </ToastProvider>
    </div>
  );
}
