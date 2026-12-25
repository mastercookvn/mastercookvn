package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractIssuanceRecords {
	private final EntityManager entities;

	private final JdbcTemplate jdbc;

	private final ContractContent content;

	public ContractIssuanceRecords(EntityManager entities, JdbcTemplate jdbc, ContractContent content) {
		this.entities = entities;
		this.jdbc = jdbc;
		this.content = content;
	}


	public List<Meal> lock(UUID orderId) {
		entities.flush();
		var order = entities.find(Order.class, orderId, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
		if (order == null) {
			throw new BookingNotFoundException();
		}
		entities.refresh(order);
		jdbc.queryForList("select id from contracts where order_id = ? order by id for update", UUID.class, orderId);
		var ids = jdbc.queryForList("select id from meals where order_id = ? order by id for update", UUID.class,
				orderId);
		return ids.stream().map(id -> {
			var meal = entities.find(Meal.class, id);
			entities.refresh(meal);
			return meal;
		}).toList();
	}


	public ContractView replay(Request request) {
		jdbc.update("""
				insert into contract_issuance_requests(actor_id, request_key, order_id, fingerprint)
				values (?, ?, ?, ?) on conflict (actor_id, request_key) do nothing
				""", request.actor(), request.key(), request.order(), request.digest());
		return jdbc.queryForObject("""
				select fingerprint, contract_id from contract_issuance_requests
				where actor_id = ? and request_key = ? for update
				""", (row, index) -> {
			if (!request.digest().equals(row.getString("fingerprint"))) {
				throw new BookingConflictException(
						"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
			}
			var contractId = row.getObject("contract_id", UUID.class);
			return contractId == null
					? null
					: content.decode(entities.find(Contract.class, contractId).getContentSnapshot());
		}, request.actor(), request.key());
	}


	public ContractView save(Request request, ContractView proposed, ContractContent.Payload payload) {
		var issued = proposed.toBuilder().id(UUID.randomUUID()).number("HD-" + UUID.randomUUID()).build();
		jdbc.update("""
				insert into contracts(id, number, order_id, content_snapshot, total_value, required_deposit,
					issued_at, quotation_valid_until, deposit_deadline, issued_by_id, status)
				values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'AWAITING_CONFIRMATION_AND_DEPOSIT')
				""", issued.id(), issued.number(), request.order(), content.encode(issued, payload),
				issued.originalTotalValue(), issued.requiredDeposit(), issued.issuedAt(), issued.quotationValidUntil(),
				issued.depositDeadline(), request.actor());
		for (var meal : issued.issuedMeals()) {
			saveMeal(meal);
		}
		entities.flush();
		jdbc.update("""
				update contract_issuance_requests set contract_id = ? where actor_id = ? and request_key = ?
				""", issued.id(), request.actor(), request.key());
		return issued;
	}


	private void saveMeal(ContractMealSnapshot snapshot) {
		var price = entities.createQuery("select p from MealPrice p where p.meal.id = :meal", MealPrice.class)
				.setParameter("meal", snapshot.mealId()).getSingleResult();
		var value = snapshot.price();
		price.setDishAmount(value.dishAmount());
		price.setServiceAmount(value.serviceAmount());
		price.setDeliveryFee(value.deliveryFee());
		price.setSurcharge(value.surcharge());
		price.setSurchargeReason(value.surchargeReason());
		price.setTaxRate(value.taxRate());
		price.setTaxAmount(value.taxAmount());
		price.setRoundingDifference(value.roundingDifference());
		price.setTotal(value.total());
		for (var compensation : snapshot.compensationPrices()) {
			jdbc.update("""
					insert into meal_compensation_prices(meal_id, equipment_type_id, name_snapshot, unit_price_snapshot)
					values (?, ?, ?, ?)
					""", snapshot.mealId(), compensation.equipmentTypeId(), compensation.nameSnapshot(),
					compensation.unitPriceSnapshot());
		}
	}

	public record Request(UUID actor, UUID key, UUID order, String digest) {
	}
}
