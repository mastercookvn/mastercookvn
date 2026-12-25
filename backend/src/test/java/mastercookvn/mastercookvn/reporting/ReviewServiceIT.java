package mastercookvn.mastercookvn.reporting;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.api.ApiTypes.MealProgress;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.contracts.ContractDtos.OnlineConfirmation;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import mastercookvn.mastercookvn.staffing.StaffingDtos.ProgressInput;
import mastercookvn.mastercookvn.staffing.StaffingService;

class ReviewServiceIT extends ContractWorkflowFixture {
	@Autowired
	private ReportingService reporting;

	@Autowired
	private StaffingService staffing;

	private UUID meal;

	@BeforeEach
	void completeMeal() {
		meal = issued.issuedMeals().getFirst().mealId();
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("REVIEW-DEPOSIT"));
		payments.manual(issued.id(), UUID.randomUUID(), deposit("REVIEW-BALANCE"));
		role("CONSULTANT");
		for (var action : MealProgress.values()) {
			staffing.progress(meal, UUID.randomUUID(), new ProgressInput(action));
		}
		role("ACCOUNTANT");
		contracts.close(meal, UUID.randomUUID());
	}


	@Test
	void onlyCompletedMealCanBeReviewed() {
		role("CUSTOMER");
		assertThatThrownBy(() -> reporting.review(issued.issuedMeals().getLast().mealId(), UUID.randomUUID(),
				new ReviewInput(5, null))).isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from reviews", Long.class)).isZero();
	}


	@Test
	void ownerAndConsultantCanRecordWithActualActor() {
		role("CONSULTANT");
		var result = reporting.review(meal, UUID.randomUUID(), new ReviewInput(4, " Phục vụ tốt "));
		assertThat(result.enteredById()).isEqualTo(ACTOR);
		assertThat(result.customerId()).isEqualTo(
				jdbc.queryForObject("select customer_id from orders where id = ?", UUID.class, issued.orderId()));
		assertThat(result.comment()).isEqualTo("Phục vụ tốt");
		assertThat(reporting.reviewDetail(meal)).isEqualTo(result);
	}


	@Test
	void strangerCannotRecordOrRead() {
		UUID stranger = UUID.randomUUID();
		jdbc.update("insert into customers(id,name,phone) values (?,'Khách khác','0900567895')", stranger);
		jdbc.update("update accounts set customer_id = ? where id = ?", stranger, ACTOR);
		entities.clear();
		role("CUSTOMER");
		assertThatThrownBy(() -> reporting.review(meal, UUID.randomUUID(), new ReviewInput(5, null)))
				.isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> reporting.reviewDetail(meal)).isInstanceOf(ApplicationException.class);
		org.springframework.security.core.context.SecurityContextHolder.getContext()
				.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
						ACTOR.toString(), null, org.springframework.security.core.authority.AuthorityUtils
								.createAuthorityList("ROLE_CUSTOMER", "ROLE_ACCOUNTANT")));
		assertThatThrownBy(() -> reporting.review(meal, UUID.randomUUID(), new ReviewInput(5, null)))
				.isInstanceOf(ApplicationException.class);
	}


	@Test
	void ratingMustBeOneThroughFive() {
		role("CUSTOMER");
		for (int invalid : new int[]{0, 6}) {
			assertThatThrownBy(() -> reporting.review(meal, UUID.randomUUID(), new ReviewInput(invalid, null)))
					.isInstanceOf(ApplicationException.class);
		}
	}


	@Test
	void sameKeyDifferentRatingConflicts() {
		role("CUSTOMER");
		UUID key = UUID.randomUUID();
		var first = reporting.review(meal, key, new ReviewInput(5, null));
		assertThat(reporting.review(meal, key, new ReviewInput(5, null))).isEqualTo(first);
		assertThatThrownBy(() -> reporting.review(meal, key, new ReviewInput(3, null)))
				.isInstanceOf(ApplicationException.class).hasMessageContaining("nội dung khác");
		assertThatThrownBy(() -> reporting.review(meal, UUID.randomUUID(), new ReviewInput(5, null)))
				.isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from reviews where meal_id = ?", Long.class, meal)).isOne();
	}


	@Test
	void reviewNotExposedAsPublicMarketingContent() {
		role("CUSTOMER");
		reporting.review(meal, UUID.randomUUID(), new ReviewInput(5, "Nội bộ"));
		assertThatThrownBy(() -> reporting.reviews(
				new ReviewFilter(mealStartsAt().toLocalDate(), mealStartsAt().toLocalDate(), null, null),
				new PageQuery(0, 20, null))).isInstanceOf(AccessDeniedException.class);
		role("ACCOUNTANT");
		assertThat(
				reporting.reviews(new ReviewFilter(mealStartsAt().toLocalDate(), mealStartsAt().toLocalDate(), 5, null),
						new PageQuery(0, 20, null)).totalElements())
				.isOne();
	}


	@Test
	void reviewPaginationUsesServiceDateAndPreservesFilteredCounts() {
		role("CUSTOMER");
		var first = reporting.review(meal, UUID.randomUUID(), new ReviewInput(4, null));
		UUID secondMeal = issued.issuedMeals().getLast().mealId();
		role("CONSULTANT");
		for (var action : MealProgress.values()) {
			staffing.progress(secondMeal, UUID.randomUUID(), new ProgressInput(action));
		}
		role("ACCOUNTANT");
		contracts.close(secondMeal, UUID.randomUUID());
		role("CUSTOMER");
		var second = reporting.review(secondMeal, UUID.randomUUID(), new ReviewInput(5, null));
		role("ACCOUNTANT");
		var day = mealStartsAt().toLocalDate();
		var page = reporting.reviews(new ReviewFilter(day, day, null, null), new PageQuery(0, 1, "rating,asc"));
		assertThat(page.totalElements()).isEqualTo(2);
		assertThat(page.hasNext()).isTrue();
		assertThat(page.items()).containsExactly(first);
		assertThat(reporting.reviews(new ReviewFilter(day, day, 5, null), new PageQuery(0, 20, null)).items())
				.containsExactly(second);
		assertThat(reporting
				.reviews(new ReviewFilter(NOW.toLocalDate(), NOW.toLocalDate(), null, null), new PageQuery(0, 20, null))
				.totalElements()).isZero();
	}
}
