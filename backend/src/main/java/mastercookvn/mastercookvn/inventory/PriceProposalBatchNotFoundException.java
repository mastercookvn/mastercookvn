package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class PriceProposalBatchNotFoundException extends ApplicationException {
	public PriceProposalBatchNotFoundException() {
		super(Kind.NOT_FOUND, "PRICE_PROPOSAL_BATCH_NOT_FOUND", "Không tìm thấy đợt đề xuất giá.");
	}
}
