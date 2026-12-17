package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentCountDetails {
	private final CountReportRepository reports;

	private final CountLineRepository countLines;

	private final EquipmentIssueLineRepository issueLines;

	private final EquipmentCompensationPricing pricing;

	public EquipmentCountDetails(CountReportRepository reports, CountLineRepository countLines,
			EquipmentIssueLineRepository issueLines, EquipmentCompensationPricing pricing) {
		this.reports = reports;
		this.countLines = countLines;
		this.issueLines = issueLines;
		this.pricing = pricing;
	}


	Optional<CountReport> find(UUID issueId) {
		return reports.findByIssueId(issueId);
	}


	CountAssessment assess(EquipmentIssue issue, CountInput request) {
		List<EquipmentIssueLine> lines = issueLines.findByIssueIds(List.of(issue.getId()));
		Map<UUID, CountLineInput> inputs = request.lines().stream()
				.collect(Collectors.toMap(CountLineInput::issueLineId, Function.identity(), (first, second) -> {
					throw new UnknownIssueLineException();
				}));
		if (!inputs.keySet().equals(lines.stream().map(EquipmentIssueLine::getId).collect(Collectors.toSet()))) {
			throw new UnknownIssueLineException();
		}
		return new CountAssessment(lines, inputs, pricing.liability(lines, inputs),
				pricing.snapshots(issue.getMeal().getId(), lines));
	}


	void save(CountReport report, boolean reportExisted, CountAssessment assessment) {
		reports.save(report);
		Map<UUID, CountLine> storedLines = reportExisted
				? countLines.findByCountReportId(report.getId()).stream()
						.collect(Collectors.toMap(line -> line.getIssueLine().getId(), Function.identity()))
				: Map.of();
		for (EquipmentIssueLine issueLine : assessment.lines()) {
			CountLineInput input = assessment.inputs().get(issueLine.getId());
			CountLine line = storedLines.getOrDefault(issueLine.getId(), new CountLine());
			line.setCountReport(report);
			line.setIssueLine(issueLine);
			line.setReturnedGood(input.returnedGood());
			line.setDamaged(input.damaged());
			line.setLost(input.lost());
			line.setCustomerLiableQuantity(assessment.liability().get(issueLine.getId()));
			line.setCompensationUnitPriceSnapshot(assessment.prices().get(issueLine.getEquipmentType().getId()));
			line.setReason(input.reason());
			countLines.save(line);
		}
	}


	CountView view(CountReport report) {
		List<CountLineView> lines = countLines.findByCountReportId(report.getId()).stream().map(line -> {
			BigDecimal amount = line.getCompensationUnitPriceSnapshot()
					.multiply(BigDecimal.valueOf(line.getCustomerLiableQuantity()));
			return new CountLineView(line.getIssueLine().getId(), line.getReturnedGood(), line.getDamaged(),
					line.getLost(), line.getCustomerLiableQuantity(), line.getCompensationUnitPriceSnapshot(), amount,
					line.getReason());
		}).toList();
		BigDecimal total = lines.stream().map(CountLineView::compensationAmount).reduce(BigDecimal.ZERO,
				BigDecimal::add);
		return new CountView(report.getId(), report.getIssue().getId(),
				report.getStatus() == CountReportStatus.CONFIRMED, report.getCountedAt(), report.getCountedBy().getId(),
				lines, total);
	}


	record CountAssessment(List<EquipmentIssueLine> lines, Map<UUID, CountLineInput> inputs,
			Map<UUID, Integer> liability, Map<UUID, BigDecimal> prices) {
	}
}
