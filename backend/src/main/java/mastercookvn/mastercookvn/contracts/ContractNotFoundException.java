package mastercookvn.mastercookvn.contracts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class ContractNotFoundException extends ApplicationException {
	public ContractNotFoundException() {
		super(Kind.NOT_FOUND, "CONTRACT_NOT_FOUND", "Không tìm thấy hợp đồng.");
	}
}
