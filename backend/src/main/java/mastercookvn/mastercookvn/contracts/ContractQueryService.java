package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.Requester;
import mastercookvn.mastercookvn.accounts.RequesterLookup;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.booking.MealPriceRepository;
import mastercookvn.mastercookvn.contracts.ContractDtos.ConfirmationView;
import mastercookvn.mastercookvn.contracts.ContractDtos.ContractSummary;
import mastercookvn.mastercookvn.contracts.ContractDtos.ContractView;
import mastercookvn.mastercookvn.payments.ContractPaymentTotal;
import mastercookvn.mastercookvn.payments.PaymentTransactionRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.persistence.DomainTypes.PaymentTransactionKind;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contract lookup (UC-DT-06): the issued snapshot plus current value, payments and balance. */
@Service
@Profile("!api-review")
public class ContractQueryService {
	private static final Set<String> SORT_FIELDS = Set.of("issuedAt", "number");

	private final ContractRepository contractRepository;

	private final DocumentConfirmationRepository confirmationRepository;

	private final PaymentTransactionRepository paymentRepository;

	private final MealPriceRepository mealPriceRepository;

	private final ContractContents contents;

	private final RequesterLookup requesters;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public ContractQueryService(ContractRepository contractRepository,
			DocumentConfirmationRepository confirmationRepository, PaymentTransactionRepository paymentRepository,
			MealPriceRepository mealPriceRepository, ContractContents contents, RequesterLookup requesters) {
		this.contractRepository = contractRepository;
		this.confirmationRepository = confirmationRepository;
		this.paymentRepository = paymentRepository;
		this.mealPriceRepository = mealPriceRepository;
		this.contents = contents;
		this.requesters = requesters;
	}


	@Transactional(readOnly = true)
	public ContractView contract(UUID contractId) {
		Requester requester = requesters.current();
		Contract contract = contractRepository.findWithOrderById(contractId)
				.filter(found -> requester.canSeeCustomer(found.getOrder().getCustomer().getId()))
				.orElseThrow(ContractNotFoundException::new);
		ContractContent content = contents.read(contract.getContentSnapshot());
		Totals totals = totals(List.of(contract)).get(contract.getId());
		ConfirmationView confirmation = confirmationRepository.findByContractId(contract.getId())
				.map(found -> new ConfirmationView(found.getId(),
						ApiTypes.ConfirmationMethod.valueOf(found.getMethod().name()),
						found.getConfirmedBy() == null ? null : found.getConfirmedBy().getId(), found.getSignerName(),
						found.getSignedAt(), found.getRecordedBy().getId(),
						found.getSignedAttachment() == null ? null : found.getSignedAttachment().getId()))
				.orElse(null);
		return new ContractView(contract.getId(), contract.getNumber(), contract.getOrder().getId(),
				contract.getOrder().getCustomer().getId(), ApiTypes.ContractStatus.valueOf(contract.getStatus().name()),
				ContractContents.version(contract.getContentSnapshot()), content.terms(), content.meals(),
				contract.getTotalValue(), totals.currentValue(), content.requiredDeposit(), contract.getIssuedAt(),
				content.quotationValidUntil(), contract.getDepositDeadline(), confirmation, totals.paid(),
				totals.refunded(), totals.balance());
	}


	@Transactional(readOnly = true)
	public PageResponse<ContractSummary> contracts(ApiTypes.ContractStatus status, UUID orderId, String q,
			PageQuery page) {
		Requester requester = requesters.current();
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.desc("issuedAt"), SORT_FIELDS);
		Page<Contract> found = contractRepository.search(
				status == null ? null : DomainTypes.ContractStatus.valueOf(status.name()), orderId,
				requester.isInternal() ? null : requiredCustomer(requester),
				requester.isInternal() ? SearchPatterns.contains(q) : null, pageable);
		Map<UUID, Totals> totals = totals(found.getContent());
		return PageQueries.toResponse(found, contract -> {
			Totals contractTotals = totals.get(contract.getId());
			return new ContractSummary(contract.getId(), contract.getNumber(), contract.getOrder().getId(),
					contract.getOrder().getCustomer().getId(),
					ApiTypes.ContractStatus.valueOf(contract.getStatus().name()), contract.getTotalValue(),
					contents.read(contract.getContentSnapshot()).requiredDeposit(), contractTotals.paid(),
					contractTotals.refunded(), contractTotals.balance(), contract.getDepositDeadline());
		});
	}


	private static UUID requiredCustomer(Requester requester) {
		// A customer account without a linked profile owns no contracts; an unmatched id returns an empty page.
		return requester.customerId() == null ? new UUID(0, 0) : requester.customerId();
	}


	private Map<UUID, Totals> totals(List<Contract> contracts) {
		if (contracts.isEmpty()) {
			return Map.of();
		}
		Map<UUID, BigDecimal> paid = new HashMap<>();
		Map<UUID, BigDecimal> refunded = new HashMap<>();
		for (ContractPaymentTotal total : paymentRepository
				.successfulTotals(contracts.stream().map(Contract::getId).toList())) {
			(total.kind() == PaymentTransactionKind.PAYMENT ? paid : refunded).put(total.contractId(), total.amount());
		}
		Map<UUID, BigDecimal> currentValues = new HashMap<>();
		mealPriceRepository
				.currentOrderValues(contracts.stream().map(contract -> contract.getOrder().getId()).toList())
				.forEach(value -> currentValues.put(value.orderId(), value.total()));
		Map<UUID, Totals> result = new HashMap<>();
		for (Contract contract : contracts) {
			BigDecimal current = currentValues.getOrDefault(contract.getOrder().getId(), BigDecimal.ZERO);
			BigDecimal paidAmount = paid.getOrDefault(contract.getId(), BigDecimal.ZERO);
			BigDecimal refundedAmount = refunded.getOrDefault(contract.getId(), BigDecimal.ZERO);
			result.put(contract.getId(), new Totals(current, paidAmount, refundedAmount,
					current.subtract(paidAmount).add(refundedAmount)));
		}
		return result;
	}


	private record Totals(BigDecimal currentValue, BigDecimal paid, BigDecimal refunded, BigDecimal balance) {
	}
}
