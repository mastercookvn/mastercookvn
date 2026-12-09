package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class UnknownIssueLineException extends ApplicationException {
	public UnknownIssueLineException() {
		super(Kind.INVALID_INPUT, "UNKNOWN_ISSUE_LINE", "Dòng kiểm đếm phải khớp đủ các dòng của phiếu xuất.");
	}
}
