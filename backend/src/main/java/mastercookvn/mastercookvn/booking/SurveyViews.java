package mastercookvn.mastercookvn.booking;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class SurveyViews {
	private final EntityManager entities;

	public SurveyViews(EntityManager entities) {
		this.entities = entities;
	}


	Map<UUID, SurveyView> views(Collection<UUID> mealIds) {
		var surveys = entities.createQuery("select s from SiteSurvey s where s.meal.id in :ids", SiteSurvey.class)
				.setParameter("ids", mealIds).getResultList();
		if (surveys.isEmpty()) {
			return Map.of();
		}
		var ids = surveys.stream().map(SiteSurvey::getId).toList();
		var answers = entities.createQuery("""
				select a from SurveyAnswer a where a.survey.id in :ids order by a.sortOrder, a.id
				""", SurveyAnswer.class).setParameter("ids", ids).getResultList().stream()
				.collect(Collectors.groupingBy(a -> a.getSurvey().getId()));
		var prices = entities.createQuery("select p from MealPrice p where p.meal.id in :ids", MealPrice.class)
				.setParameter("ids", mealIds).getResultList().stream()
				.collect(Collectors.toMap(p -> p.getMeal().getId(), MealPrice::getDeliveryFee));
		return surveys.stream().collect(Collectors.toMap(s -> s.getMeal().getId(), s -> SurveyView.builder()
				.id(s.getId()).mealId(s.getMeal().getId()).distanceKm(s.getDistanceKm()).notes(s.getNotes())
				.recordedById(s.getRecordedBy().getId()).recordedAt(s.getRecordedAt())
				.agreedSurcharge(s.getAgreedSurcharge()).surchargeReason(s.getSurchargeReason())
				.deliveryFee(prices.getOrDefault(s.getMeal().getId(), BigDecimal.ZERO))
				.answers(answers.getOrDefault(s.getId(), List.of()).stream()
						.map(a -> new SurveyAnswerInput(a.getSortOrder(), a.getQuestion(), a.getAnswer())).toList())
				.build()));
	}
}
