import { RemoteSync } from "@/components/layout/RemoteSync";
import { Surface } from "@/components/layout/Surface";
import { HashSpotlight } from "@/components/layout/site/HashSpotlight";
import { SiteFooter } from "@/components/layout/site/SiteFooter";
import { SiteNavbar } from "@/components/layout/site/SiteNavbar";
import { ToastProvider } from "@/components/ui/Toast";

export default function StorefrontLayout({ children }: LayoutProps<"/">) {
  return (
    <Surface surface="site">
      <RemoteSync />
      <HashSpotlight />
      <ToastProvider>
        <SiteNavbar />
        <main>{children}</main>
        <SiteFooter />
      </ToastProvider>
    </Surface>
  );
}
