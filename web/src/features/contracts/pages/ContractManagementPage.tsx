import { WorkspaceTabs } from "@/components/layout/workspace/WorkspaceTabs";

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
      showTitle={false}
      header={<ContractSummaryBar number={number} />}
      panels={{
        overview: <AdminOverviewPanel number={number} />,
        payment: <RecordPaymentForm number={number} />,
        addendum: <AddendumDraftPanel number={number} />,
        cancel: <CancelMealsForm number={number} staff />,
        settlement: <SettlementPanel number={number} />,
      }}
    />
  );
}
