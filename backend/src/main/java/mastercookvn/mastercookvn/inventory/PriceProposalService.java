package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.application.IdempotencyKeyReusedException;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PriceDecisionInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PriceProposalBatchView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PriceProposalLineView;
import mastercookvn.mastercookvn.persistence.DomainTypes.PriceDecision;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monthly ingredient price proposals. The scheduled run and the manager's on-demand command share
 * {@link #ensureCurrent(PriceProposalSource)}; the batch is anchored to the start of the month even when created late.
 */
@Service
@Profile("!api-review")
public class PriceProposalService {
	private static final Set<String> BATCH_SORT_FIELDS = Set.of("month");

	private static final Map<String, String> LINE_SORT_FIELDS = Map.of("ingredientName", "ingredient.name");

	private static final Sort.Order MONTH_DESC = Sort.Order.desc("month");

	private static final Sort.Order INGREDIENT_NAME_ASC = Sort.Order.asc("ingredient.name");

	private final PriceProposalBatchRepository batchRepository;

	private final PriceProposalLineRepository lineRepository;

	private final IngredientPurchaseLineRepository purchaseLineRepository;

	private final InventoryActors actors;

	private final BusinessClock clock;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public PriceProposalService(PriceProposalBatchRepository batchRepository,
			PriceProposalLineRepository lineRepository, IngredientPurchaseLineRepository purchaseLineRepository,
			InventoryActors actors, BusinessClock clock) {
		this.batchRepository = batchRepository;
		this.lineRepository = lineRepository;
		this.purchaseLineRepository = purchaseLineRepository;
		this.actors = actors;
		this.clock = clock;
	}


	@Transactional(readOnly = true)
	public PageResponse<PriceProposalBatchView> batches(PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, MONTH_DESC, BATCH_SORT_FIELDS);
		Page<PriceProposalBatch> found = batchRepository.findAll(pageable);
		Map<UUID, PriceProposalLineCounts> counts = counts(
				found.getContent().stream().map(PriceProposalBatch::getId).toList());
		return PageQueries.toResponse(found, batch -> toView(batch, counts.get(batch.getId())));
	}


	@Transactional
	public PriceProposalBatchView ensureCurrent(PriceProposalSource source) {
		YearMonth month = clock.currentMonth();
		OffsetDateTime anchor = BusinessClock.startOf(month);
		OffsetDateTime windowStart = anchor.minusDays(WeightedPurchasePrice.WINDOW_DAYS);
		int created = batchRepository.insertIfAbsent(UUID.randomUUID(), month.atDay(1), anchor, windowStart, anchor,
				clock.now(), source.name());
		PriceProposalBatch batch = batchRepository.findByMonth(month).orElseThrow(IllegalStateException::new);
		if (created == 1) {
			createLines(batch);
		}
		return toView(batch, counts(List.of(batch.getId())).get(batch.getId()));
	}


	@Transactional(readOnly = true)
	public PriceProposalBatchView batch(UUID batchId) {
		PriceProposalBatch batch = batchRepository.findById(batchId)
				.orElseThrow(PriceProposalBatchNotFoundException::new);
		return toView(batch, counts(List.of(batchId)).get(batchId));
	}


	@Transactional(readOnly = true)
	public PageResponse<PriceProposalLineView> proposalLines(UUID batchId, Boolean processed, PageQuery page) {
		if (batchRepository.findById(batchId).isEmpty()) {
			throw new PriceProposalBatchNotFoundException();
		}
		Pageable pageable = PageQueries.toPageable(page, INGREDIENT_NAME_ASC, LINE_SORT_FIELDS);
		return PageQueries.toResponse(lineRepository.search(batchId, processed, pageable),
				PriceProposalService::toView);
	}


	@Transactional
	public PriceProposalLineView decision(UUID lineId, UUID idempotencyKey, PriceDecisionInput request) {
		lineRepository.findByDecisionIdempotencyKey(idempotencyKey)
				.filter(replayed -> !replayed.getId().equals(lineId)).ifPresent(replayed -> {
					throw new IdempotencyKeyReusedException();
				});
		UUID batchId = lineRepository.findBatchIdById(lineId).orElseThrow(PriceProposalLineNotFoundException::new);
		// Batch first, then line: decisions of one batch run one at a time, so its status is updated reliably.
		PriceProposalBatch batch = batchRepository.findByIdForUpdate(batchId).orElseThrow(IllegalStateException::new);
		PriceProposalLine line = lineRepository.findByIdForUpdate(lineId)
				.orElseThrow(PriceProposalLineNotFoundException::new);
		if (line.getStatus() != null) {
			if (idempotencyKey.equals(line.getDecisionIdempotencyKey())) {
				return toView(line);
			}
			throw new PriceProposalLineAlreadyProcessedException();
		}
		PriceDecision decision = PriceDecision.valueOf(request.decision().name());
		BigDecimal selected = selectedPrice(decision, line, request.selectedPrice());
		line.setStatus(decision);
		line.setSelectedPrice(selected);
		line.setProcessedBy(actors.current());
		line.setProcessedAt(clock.now());
		line.setDecisionIdempotencyKey(idempotencyKey);
		if (selected != null) {
			line.getIngredient().setCurrentPrice(selected);
		}
		PriceProposalLineCounts counts = counts(List.of(batchId)).get(batchId);
		if (counts.processedLines() == counts.totalLines()) {
			batch.setStatus(PriceProposalBatchStatus.COMPLETED);
		}
		return toView(line);
	}


	/** ACCEPTED takes the proposal, ADJUSTED the manager's price, SKIPPED keeps the current price. */
	private static BigDecimal selectedPrice(PriceDecision decision, PriceProposalLine line, BigDecimal adjusted) {
		return switch (decision) {
			case ACCEPTED -> line.getProposedPrice();
			case ADJUSTED -> {
				if (adjusted == null) {
					throw new SelectedPriceRequiredException();
				}
				yield adjusted;
			}
			case SKIPPED -> null;
		};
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


	private Map<UUID, PriceProposalLineCounts> counts(List<UUID> batchIds) {
		Map<UUID, PriceProposalLineCounts> counts = batchIds.isEmpty()
				? Map.of()
				: lineRepository.countByBatchIdIn(batchIds).stream()
						.collect(Collectors.toMap(PriceProposalLineCounts::batchId, Function.identity()));
		return batchIds.stream().collect(Collectors.toMap(Function.identity(),
				id -> counts.getOrDefault(id, new PriceProposalLineCounts(id, 0, 0))));
	}


	private static PriceProposalBatchView toView(PriceProposalBatch batch, PriceProposalLineCounts counts) {
		return new PriceProposalBatchView(batch.getId(), batch.getMonth(), batch.getCalculationAt(),
				batch.getFromDate(), batch.getToDate(), batch.getCreatedAt(), (int) counts.totalLines(),
				(int) counts.processedLines());
	}


	private static PriceProposalLineView toView(PriceProposalLine line) {
		Ingredient ingredient = line.getIngredient();
		return new PriceProposalLineView(line.getId(), ingredient.getId(), ingredient.getName(),
				ingredient.getStandardUnit(), line.getPreviousPrice(), line.getProposedPrice(), line.getSelectedPrice(),
				line.getStatus() == null ? null : ApiTypes.PriceDecision.valueOf(line.getStatus().name()),
				line.getProcessedBy() == null ? null : line.getProcessedBy().getId(), line.getProcessedAt());
	}
}
