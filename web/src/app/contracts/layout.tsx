import { RemoteSync } from "@/components/layout/RemoteSync";

/** Contract documents open outside both shells, so they load the records themselves. */
export default function ContractDocumentLayout({
  children,
}: LayoutProps<"/contracts">) {
  return (
    <>
      <div data-print="hide">
        <RemoteSync />
      </div>
      {children}
    </>
  );
}
