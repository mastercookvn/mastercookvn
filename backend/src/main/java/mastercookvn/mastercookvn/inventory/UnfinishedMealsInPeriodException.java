package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class UnfinishedMealsInPeriodException extends ApplicationException {
	public UnfinishedMealsInPeriodException() {
		super(Kind.CONFLICT, "UNFINISHED_MEALS_IN_PERIOD",
				"Còn bữa tiệc trong tháng chưa phục vụ xong hoặc chưa có giá trị món.");
	}
}
