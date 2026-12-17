package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.persistence.PageQueries;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentIssueRecords {
	private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

	private static final LocalDate EARLIEST_DATE = LocalDate.of(1970, 1, 1);

	private static final LocalDate LATEST_DATE = LocalDate.of(2200, 1, 1);

	private static final Map<String, String> SORT_FIELDS = Map.of("startsAt", "meal.startsAt");

	private final EquipmentIssueRepository issues;

	private final EquipmentIssueLineRepository lines;

	private final CountReportRepository counts;

	private final MealCompensationPriceRepository prices;

	public EquipmentIssueRecords(EquipmentIssueRepository issues, EquipmentIssueLineRepository lines,
			CountReportRepository counts, MealCompensationPriceRepository prices) {
		this.issues = issues;
		this.lines = lines;
		this.counts = counts;
		this.prices = prices;
	}


	PageResponse<IssueView> issues(LocalDate from, LocalDate to, ApiTypes.EquipmentIssueStatus status, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("meal.startsAt"), SORT_FIELDS);
		DomainTypes.EquipmentIssueStatus issueStatus = status == null
				? null
				: DomainTypes.EquipmentIssueStatus.valueOf(status.name());
		Page<EquipmentIssue> result = issues.search(startOfDay(from == null ? EARLIEST_DATE : from),
				startOfDay((to == null ? LATEST_DATE : to).plusDays(1)), issueStatus, pageable);
		Map<UUID, IssueView> views = views(result.getContent()).stream()
				.collect(Collectors.toMap(IssueView::id, Function.identity()));
		return PageQueries.toResponse(result, issue -> views.get(issue.getId()));
	}


	Optional<EquipmentIssue> findByMeal(UUID mealId) {
		return issues.findByMealId(mealId);
	}


	EquipmentIssue lock(UUID id) {
		return issues.findByIdForUpdate(id).orElseThrow(EquipmentIssueNotFoundException::new);
	}


	long nextCodeNumber() {
		return issues.nextCodeNumber();
	}


	EquipmentIssue save(EquipmentIssue issue) {
		return issues.save(issue);
	}


	boolean hasActiveContract(UUID mealId) {
		return issues.mealHasContractWithStatus(mealId, ContractStatus.ACTIVE);
	}


	List<EquipmentIssueLine> lines(UUID issueId) {
		return lines.findByIssueIds(List.of(issueId));
	}


	void deleteDraftLines(UUID issueId) {
		lines.deleteDraftLines(issueId);
	}


	void saveLines(EquipmentIssue issue, List<IssueLineInput> inputs, Map<UUID, EquipmentType> types,
			Map<UUID, Integer> planned) {
		for (IssueLineInput input : inputs) {
			EquipmentType type = types.get(input.equipmentTypeId());
			EquipmentIssueLine line = new EquipmentIssueLine();
			line.setIssue(issue);
			line.setEquipmentType(type);
			line.setNameSnapshot(type.getName());
			line.setUnitSnapshot(type.getUnit());
			line.setPlannedQuantity(planned.getOrDefault(type.getId(), 0));
			line.setQuantity(input.quantity());
			lines.save(line);
		}
	}


	IssueView view(EquipmentIssue issue) {
		return views(List.of(issue)).getFirst();
	}


	private List<IssueView> views(List<EquipmentIssue> result) {
		List<UUID> issueIds = result.stream().map(EquipmentIssue::getId).toList();
		Map<UUID, List<EquipmentIssueLine>> linesByIssue = lines.findByIssueIds(issueIds).stream()
				.collect(Collectors.groupingBy(line -> line.getIssue().getId()));
		Map<UUID, UUID> reportIds = counts.findByIssueIdIn(issueIds).stream()
				.collect(Collectors.toMap(report -> report.getIssue().getId(), CountReport::getId));
		Map<UUID, Map<UUID, BigDecimal>> pricesByMeal = new HashMap<>();
		prices.findByIdMealIdIn(result.stream().map(issue -> issue.getMeal().getId()).distinct().toList())
				.forEach(price -> pricesByMeal.computeIfAbsent(price.getId().mealId(), mealId -> new HashMap<>())
						.put(price.getId().equipmentTypeId(), price.getUnitPriceSnapshot()));
		return result.stream().map(issue -> {
			Map<UUID, BigDecimal> mealPrices = pricesByMeal.getOrDefault(issue.getMeal().getId(), Map.of());
			List<IssueLineView> issueLines = linesByIssue.getOrDefault(issue.getId(), List.of()).stream()
					.map(line -> new IssueLineView(line.getId(), line.getEquipmentType().getId(),
							line.getNameSnapshot(), line.getUnitSnapshot(), line.getPlannedQuantity(),
							line.getQuantity(), mealPrices.get(line.getEquipmentType().getId())))
					.toList();
			UUID actorId = issue.getIssuedAt() == null ? null : issue.getIssuedBy().getId();
			return new IssueView(issue.getId(), issue.getMeal().getId(),
					ApiTypes.EquipmentIssueStatus.valueOf(issue.getStatus().name()), issue.getIssuedAt(), actorId,
					issueLines, reportIds.get(issue.getId()));
		}).toList();
	}


	private static OffsetDateTime startOfDay(LocalDate date) {
		return date.atStartOfDay(BUSINESS_ZONE).toOffsetDateTime();
	}
}
