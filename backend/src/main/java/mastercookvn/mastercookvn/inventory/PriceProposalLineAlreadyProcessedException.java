package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class PriceProposalLineAlreadyProcessedException extends ApplicationException {
	public PriceProposalLineAlreadyProcessedException() {
		super(Kind.CONFLICT, "PRICE_PROPOSAL_LINE_ALREADY_PROCESSED", "Dòng đề xuất giá đã được xử lý.");
	}
}
