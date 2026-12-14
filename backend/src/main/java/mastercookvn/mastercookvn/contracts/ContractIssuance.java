package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.booking.Order;
import mastercookvn.mastercookvn.contracts.ContractDtos.CompensationSnapshot;
import mastercookvn.mastercookvn.contracts.ContractDtos.ContractMealSnapshot;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.equipment.MealCompensationPrice;
import mastercookvn.mastercookvn.equipment.MealCompensationPriceRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.settings.BookingRules;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Issues the shared contract of an order in the same transaction that accepts it (UC-HD-01): there is no separate
 * issuing step. The deposit deadline is the temporary hold deadline; the quotation validity never extends it.
 */
@Component
@Profile("!api-review")
public class ContractIssuance {
	private static final String NUMBER_FORMAT = "HD-%06d";

	private final ContractRepository contractRepository;

	private final MealCompensationPriceRepository compensationPriceRepository;

	private final ContractContents contents;

	private final EntityManager entityManager;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public ContractIssuance(ContractRepository contractRepository,
			MealCompensationPriceRepository compensationPriceRepository, ContractContents contents,
			EntityManager entityManager) {
		this.contractRepository = contractRepository;
		this.compensationPriceRepository = compensationPriceRepository;
		this.contents = contents;
		this.entityManager = entityManager;
	}


	/**
	 * @param order    the order being accepted, with its customer loaded
	 * @param meals    the snapshot of every meal, in meal order, including the compensation price of each reserved
	 *                 equipment type
	 * @param issuedAt the acceptance time
	 * @param deadline the temporary hold deadline, also the confirmation and deposit deadline
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public Contract issue(Order order, List<ContractMealSnapshot> meals, OffsetDateTime issuedAt,
			OffsetDateTime deadline, BookingRules rules) {
		BigDecimal total = meals.stream().map(meal -> meal.price().total()).reduce(BigDecimal.ZERO, BigDecimal::add);
		// At least the minimum share: rounding up keeps the deposit from falling below TS02.
		BigDecimal requiredDeposit = total.multiply(rules.minimumDepositRate()).setScale(0, RoundingMode.CEILING);
		ContractContent content = new ContractContent(order.getCustomer().getName(), order.getCustomer().getPhone(),
				ContractTerms.standard(rules), meals, total, rules.minimumDepositRate(), requiredDeposit,
				issuedAt.plusDays(rules.quotationValidityDays()));

		Contract contract = new Contract();
		contract.setNumber(NUMBER_FORMAT.formatted(contractRepository.nextNumber()));
		contract.setOrder(order);
		contract.setContentSnapshot(contents.write(content));
		contract.setTotalValue(total);
		contract.setIssuedAt(issuedAt);
		contract.setDepositDeadline(deadline);
		contract.setStatus(ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT);
		Contract saved = contractRepository.save(contract);

		for (ContractMealSnapshot meal : meals) {
			for (CompensationSnapshot compensation : meal.compensationPrices()) {
				MealCompensationPrice price = new MealCompensationPrice();
				price.setId(new MealCompensationPrice.Key(meal.mealId(), compensation.equipmentTypeId()));
				price.setMeal(entityManager.getReference(Meal.class, meal.mealId()));
				price.setEquipmentType(entityManager.getReference(EquipmentType.class, compensation.equipmentTypeId()));
				price.setNameSnapshot(compensation.nameSnapshot());
				price.setUnitPriceSnapshot(compensation.unitPriceSnapshot());
				compensationPriceRepository.save(price);
			}
		}
		return saved;
	}
}
