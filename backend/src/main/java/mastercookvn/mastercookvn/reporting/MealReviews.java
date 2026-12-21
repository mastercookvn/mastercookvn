package mastercookvn.mastercookvn.reporting;

import java.util.UUID;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class MealReviews {
	private final ReviewContext context;

	private final ReviewRecords records;

	private final ReviewQueries queries;

	private final Validator validator;

	public MealReviews(ReviewContext context, ReviewRecords records, ReviewQueries queries, Validator validator) {
		this.context = context;
		this.records = records;
		this.queries = queries;
		this.validator = validator;
	}


	public ReviewView record(UUID id, UUID key, ReviewInput input) {
		var meal = context.meal(id, true);
		if (input == null || !validator.validate(input).isEmpty()) {
			throw new ApplicationException(Kind.INVALID_INPUT, "INVALID_REVIEW", "Điểm đánh giá phải từ 1 đến 5.");
		}
		UUID actor = context.actor();
		UUID replay = records.claim(actor, key, id, input);
		if (replay != null) {
			return records.byId(replay);
		}
		if (meal.getStatus() != MealStatus.COMPLETED || records.forMeal(id).isPresent()) {
			throw new ApplicationException(Kind.CONFLICT, "REVIEW_NOT_ALLOWED",
					"Chỉ bữa đã hoàn tất và chưa có đánh giá mới được ghi nhận.");
		}
		return records.insert(meal, actor, key, input);
	}


	public ReviewView detail(UUID meal) {
		context.meal(meal, false);
		return records.forMeal(meal).orElseThrow(ReviewContext::missing);
	}


	public PageResponse<ReviewView> list(ReviewFilter filter, PageQuery page) {
		context.accountant();
		return queries.list(filter, page);
	}
}
