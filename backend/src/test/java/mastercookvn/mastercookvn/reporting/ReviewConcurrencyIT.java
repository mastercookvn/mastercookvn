package mastercookvn.mastercookvn.reporting;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.MealProgress;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.contracts.CommittedContractWorkflowFixture;
import mastercookvn.mastercookvn.contracts.ContractDtos.OnlineConfirmation;
import mastercookvn.mastercookvn.reporting.ReportingDtos.ReviewInput;
import mastercookvn.mastercookvn.staffing.StaffingDtos.ProgressInput;
import mastercookvn.mastercookvn.staffing.StaffingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ReviewConcurrencyIT extends CommittedContractWorkflowFixture {
	@Autowired
	private ReportingService reporting;

	@Autowired
	private StaffingService staffing;

	private UUID meal;

	@BeforeEach
	void completeAndCommitMeal() {
		meal = issued.issuedMeals().getFirst().mealId();
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("REVIEW-RACE-DEPOSIT"));
		payments.manual(issued.id(), UUID.randomUUID(), deposit("REVIEW-RACE-BALANCE"));
		role("CONSULTANT");
		for (var action : MealProgress.values()) {
			staffing.progress(meal, UUID.randomUUID(), new ProgressInput(action));
		}
		role("ACCOUNTANT");
		contracts.close(meal, UUID.randomUUID());
		commitFixture();
	}


	@Test
	void concurrentReviewsCreateOneRow() throws Exception {
		var outcomes = race(() -> record(UUID.randomUUID()), () -> record(UUID.randomUUID()));
		assertThat(outcomes).containsExactlyInAnyOrder("RECORDED", "CONFLICT");
		assertThat(jdbc.queryForObject("select count(*) from reviews where meal_id = ?", Long.class, meal)).isOne();
		assertThat(jdbc.queryForObject("select entered_by_id from reviews where meal_id = ?", UUID.class, meal))
				.isEqualTo(ACTOR);
	}


	@Test
	void concurrentReplayReturnsTheSameCommittedReview() throws Exception {
		UUID key = UUID.randomUUID();
		var outcomes = race(() -> {
			role("CUSTOMER");
			return reporting.review(meal, key, new ReviewInput(5, "Nội bộ"));
		}, () -> {
			role("CONSULTANT");
			return reporting.review(meal, key, new ReviewInput(5, "Nội bộ"));
		});
		assertThat(outcomes.getFirst()).isEqualTo(outcomes.getLast());
		assertThat(jdbc.queryForObject("select count(*) from review_requests where meal_id = ?", Long.class, meal))
				.isOne();
	}


	private String record(UUID key) {
		role("CUSTOMER");
		try {
			reporting.review(meal, key, new ReviewInput(5, null));
			return "RECORDED";
		} catch (ApplicationException failure) {
			assertThat(failure.kind()).isEqualTo(ApplicationException.Kind.CONFLICT);
			return "CONFLICT";
		}
	}
}
