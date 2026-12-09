package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class MealNotReadyForIssueException extends ApplicationException {
	public MealNotReadyForIssueException() {
		super(Kind.CONFLICT, "MEAL_NOT_READY_FOR_ISSUE",
				"Bữa tiệc phải đang chuẩn bị và hợp đồng đang hiệu lực mới xuất được dụng cụ.");
	}
}
