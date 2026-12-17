package mastercookvn.mastercookvn.inventory;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PriceDecisionInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PriceProposalBatchView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PriceProposalLineView;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monthly ingredient price proposals. The scheduled run and the manager's
 * on-demand command share {@link #ensureCurrent(PriceProposalSource)}; the
 * batch is anchored to the start of the month even when created late.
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

	private final PriceProposalGeneration generation;

	private final PriceProposalDecisions decisions;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public PriceProposalService(PriceProposalBatchRepository batchRepository,
			PriceProposalLineRepository lineRepository, PriceProposalGeneration generation,
			PriceProposalDecisions decisions) {
		this.batchRepository = batchRepository;
		this.lineRepository = lineRepository;
		this.generation = generation;
		this.decisions = decisions;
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
		PriceProposalBatch batch = generation.ensureCurrent(source);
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
		return toView(decisions.decide(lineId, idempotencyKey, request));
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
