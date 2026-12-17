package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.application.IdempotencyKeyReusedException;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PriceDecisionInput;
import mastercookvn.mastercookvn.persistence.DomainTypes.PriceDecision;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class PriceProposalDecisions {
	private final PriceProposalBatchRepository batchRepository;

	private final PriceProposalLineRepository lineRepository;

	private final InventoryActors actors;

	private final BusinessClock clock;

	public PriceProposalDecisions(PriceProposalBatchRepository batchRepository,
			PriceProposalLineRepository lineRepository, InventoryActors actors, BusinessClock clock) {
		this.batchRepository = batchRepository;
		this.lineRepository = lineRepository;
		this.actors = actors;
		this.clock = clock;
	}


	PriceProposalLine decide(UUID lineId, UUID idempotencyKey, PriceDecisionInput request) {
		lineRepository.findByDecisionIdempotencyKey(idempotencyKey).filter(replayed -> !replayed.getId().equals(lineId))
				.ifPresent(replayed -> {
					throw new IdempotencyKeyReusedException();
				});
		UUID batchId = lineRepository.findBatchIdById(lineId).orElseThrow(PriceProposalLineNotFoundException::new);
		PriceProposalBatch batch = batchRepository.findByIdForUpdate(batchId).orElseThrow(IllegalStateException::new);
		PriceProposalLine line = lineRepository.findByIdForUpdate(lineId)
				.orElseThrow(PriceProposalLineNotFoundException::new);
		if (line.getStatus() != null) {
			if (idempotencyKey.equals(line.getDecisionIdempotencyKey())) {
				return line;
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
		PriceProposalLineCounts counts = lineRepository.countByBatchIdIn(List.of(batchId)).stream().findFirst()
				.orElse(new PriceProposalLineCounts(batchId, 0, 0));
		if (counts.processedLines() == counts.totalLines()) {
			batch.setStatus(PriceProposalBatchStatus.COMPLETED);
		}
		return line;
	}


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
}
