import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";
import { RemoteDataGate } from "@/components/ui/RemoteDataGate";

import { AddendumDraftPanel } from "../components/addendum/AddendumDraftPanel";
import { CancelMealsForm } from "../components/cancellation/CancelMealsForm";
import { AdminOverviewPanel } from "../components/issuance/AdminOverviewPanel";
import { ContractSummaryBar } from "../components/issuance/ContractSummaryBar";
import { RecordPaymentForm } from "../components/payment/RecordPaymentForm";
import { SettlementPanel } from "../components/settlement/SettlementPanel";

export function ContractManagementPage({ number }: { number: string }) {
  return (
    <WorkspaceTabs
      screen="contractDetail"
      header={<ContractSummaryBar number={number} />}
      panels={{
        overview: (
          <RemoteDataGate>
            <AdminOverviewPanel number={number} />
          </RemoteDataGate>
        ),
        payment: (
          <RemoteDataGate>
            <RecordPaymentForm number={number} />
          </RemoteDataGate>
        ),
        addendum: (
          <RemoteDataGate>
            <AddendumDraftPanel number={number} />
          </RemoteDataGate>
        ),
        cancel: (
          <RemoteDataGate>
            <CancelMealsForm number={number} staff />
          </RemoteDataGate>
        ),
        settlement: (
          <RemoteDataGate>
            <SettlementPanel number={number} />
          </RemoteDataGate>
        ),
      }}
    />
  );
}
