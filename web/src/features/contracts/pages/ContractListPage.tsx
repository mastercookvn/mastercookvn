import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";
import { RemoteDataGate } from "@/components/ui/RemoteDataGate";

import { ContractTable } from "../components/list/ContractTable";
import { ReceivableQueueTable } from "../components/queues/ReceivableQueueTable";
import { RefundQueueTable } from "../components/queues/RefundQueueTable";

export function ContractListPage() {
  return (
    <WorkspaceTabs
      screen="contracts"
      panels={{
        list: (
          <RemoteDataGate>
            <ContractTable />
          </RemoteDataGate>
        ),
        receivables: (
          <RemoteDataGate>
            <ReceivableQueueTable />
          </RemoteDataGate>
        ),
        refunds: (
          <RemoteDataGate>
            <RefundQueueTable />
          </RemoteDataGate>
        ),
      }}
    />
  );
}
