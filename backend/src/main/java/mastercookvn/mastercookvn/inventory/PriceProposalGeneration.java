package mastercookvn.mastercookvn.inventory;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.inventory.PriceProposalBatchRepository.NewBatch;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class PriceProposalGeneration {
	private final PriceProposalBatchRepository batchRepository;

	private final PriceProposalLineRepository lineRepository;

	private final IngredientPurchaseLineRepository purchaseLineRepository;

	private final BusinessClock clock;

	public PriceProposalGeneration(PriceProposalBatchRepository batchRepository,
			PriceProposalLineRepository lineRepository, IngredientPurchaseLineRepository purchaseLineRepository,
			BusinessClock clock) {
		this.batchRepository = batchRepository;
		this.lineRepository = lineRepository;
		this.purchaseLineRepository = purchaseLineRepository;
		this.clock = clock;
	}


	PriceProposalBatch ensureCurrent(PriceProposalSource source) {
		YearMonth month = clock.currentMonth();
		OffsetDateTime anchor = BusinessClock.startOf(month);
		OffsetDateTime windowStart = anchor.minusDays(WeightedPurchasePrice.WINDOW_DAYS);
		int created = batchRepository.insertIfAbsent(new NewBatch(UUID.randomUUID(), month.atDay(1), anchor,
				windowStart, anchor, clock.now(), source.name()));
		PriceProposalBatch batch = batchRepository.findByMonth(month).orElseThrow(IllegalStateException::new);
		if (created == 1) {
			createLines(batch);
		}
		return batch;
	}


	private void createLines(PriceProposalBatch batch) {
		Map<Ingredient, List<WeightedPurchasePrice.Purchase>> purchases = new LinkedHashMap<>();
		for (IngredientPurchaseLine line : purchaseLineRepository.findEnteredBetween(batch.getFromDate(),
				batch.getToDate())) {
			purchases.computeIfAbsent(line.getIngredient(), ingredient -> new ArrayList<>())
					.add(new WeightedPurchasePrice.Purchase(line.getReceipt().getEnteredAt(), line.getQuantity(),
							line.getUnitPrice()));
		}
		purchases.forEach((ingredient, bought) -> {
			PriceProposalLine line = new PriceProposalLine();
			line.setBatch(batch);
			line.setIngredient(ingredient);
			line.setPreviousPrice(ingredient.getCurrentPrice());
			line.setProposedPrice(WeightedPurchasePrice.proposedPrice(batch.getFromDate(), bought));
			lineRepository.save(line);
		});
		if (purchases.isEmpty()) {
			batch.setStatus(PriceProposalBatchStatus.COMPLETED);
		}
	}
}
