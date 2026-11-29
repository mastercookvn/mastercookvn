"use client";

import { useState } from "react";

import { Alert } from "@/components/ui/Alert";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { useQueryParam } from "@/hooks/useQueryParam";
import { useDemoState } from "@/lib/demoStore";
import type { Contract } from "@/models/contracts";

import { ConfirmContractDialog } from "./ConfirmContractDialog";

export function ActivationChecklist({ contract }: { contract: Contract }) {
  const confirmed = useDemoState((state) => state.contractConfirmed);
  const deposited = useDemoState((state) => state.depositPaid);
  const confirmation = useDemoState((state) => state.contractConfirmation);
  const issued = useDemoState((state) => state.contractIssued);
  const [, setTab] = useQueryParam("tab");
  const [dialogOpen, setDialogOpen] = useState(false);

  // BR08: the facility issues first; the customer confirms an issued contract.
  if (!issued) {
    return (
      <Alert tone="wait">
        Hợp đồng đang được chuẩn bị. Bạn có thể đồng ý và đặt cọc khi hợp đồng
        sẵn sàng.
      </Alert>
    );
  }

  return (
    <div className="card l-stack">
      <h3 className="card-title card-title-flush">Để hợp đồng có hiệu lực</h3>
      <div className="l-between">
        {confirmed ? (
          <Badge tone="good">
            {confirmation
              ? `Đã đồng ý lúc ${confirmation.confirmedAt}`
              : "Đã đồng ý"}
          </Badge>
        ) : (
          <>
            <Badge tone="wait">Chưa đồng ý</Badge>
            <Button
              variant="primary"
              size="sm"
              onClick={() => setDialogOpen(true)}
            >
              Đồng ý hợp đồng
            </Button>
          </>
        )}
      </div>
      <div className="l-between">
        {deposited ? (
          <Badge tone="good">Đã đặt cọc</Badge>
        ) : (
          <>
            <Badge tone="wait">Chưa đặt cọc</Badge>
            <Button
              variant="inverse"
              size="sm"
              onClick={() => setTab("payment")}
            >
              Đặt cọc
            </Button>
          </>
        )}
      </div>
      <p className="text-small text-soft">
        Làm việc nào trước cũng được. Bạn cũng có thể ký hợp đồng giấy tại quầy
        của chúng tôi.
      </p>
      <ConfirmContractDialog
        contract={contract}
        open={dialogOpen}
        onOpenChange={setDialogOpen}
      />
    </div>
  );
}
