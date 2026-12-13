package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class PriceProposalLineNotFoundException extends ApplicationException {
	public PriceProposalLineNotFoundException() {
		super(Kind.NOT_FOUND, "PRICE_PROPOSAL_LINE_NOT_FOUND", "Không tìm thấy dòng đề xuất giá.");
	}
}
