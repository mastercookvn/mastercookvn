package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.settings.BusinessSettings;
import mastercookvn.mastercookvn.settings.BusinessSettingsRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentCompensationPricing {
	private static final BigDecimal DEFAULT_EXEMPT_LOSS_RATE = new BigDecimal("0.01");

	private final MealCompensationPriceRepository prices;

	private final BusinessSettingsRepository settings;

	private final EquipmentActors actors;

	public EquipmentCompensationPricing(MealCompensationPriceRepository prices, BusinessSettingsRepository settings,
			EquipmentActors actors) {
		this.prices = prices;
		this.settings = settings;
		this.actors = actors;
	}


	Map<UUID, Integer> liability(List<EquipmentIssueLine> lines, Map<UUID, CountLineInput> inputs) {
		BigDecimal exemptLossRate = settings
				.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(actors.now())
				.map(BusinessSettings::getCompensationExemptLossRate).orElse(DEFAULT_EXEMPT_LOSS_RATE);
		return lines.stream().collect(Collectors.toMap(EquipmentIssueLine::getId, line -> CompensationPolicy
				.customerLiableQuantity(line.getQuantity(), inputs.get(line.getId()), exemptLossRate)));
	}


	Map<UUID, BigDecimal> snapshots(UUID mealId, List<EquipmentIssueLine> lines) {
		Map<UUID, BigDecimal> snapshots = prices.findByIdMealIdIn(List.of(mealId)).stream().collect(Collectors
				.toMap(price -> price.getId().equipmentTypeId(), MealCompensationPrice::getUnitPriceSnapshot));
		if (!snapshots.keySet()
				.containsAll(lines.stream().map(line -> line.getEquipmentType().getId()).collect(Collectors.toSet()))) {
			throw new CompensationPriceMissingException();
		}
		return snapshots;
	}
}
