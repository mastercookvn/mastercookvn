package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.booking.MealRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentReservationStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import mastercookvn.mastercookvn.settings.BusinessSettings;
import mastercookvn.mastercookvn.settings.BusinessSettingsRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!api-review")
public class EquipmentService implements EquipmentOperations {
	private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

	private static final BigDecimal DEFAULT_EXEMPT_LOSS_RATE = new BigDecimal("0.01");

	private static final LocalDate EARLIEST_DATE = LocalDate.of(1970, 1, 1);

	private static final LocalDate LATEST_DATE = LocalDate.of(2200, 1, 1);

	private static final String PURCHASE_CODE_FORMAT = "NDC-%06d";

	private static final String ISSUE_CODE_FORMAT = "XDC-%06d";

	private static final Set<String> TYPE_SORT_FIELDS = Set.of("name");

	private static final Map<String, String> PURCHASE_SORT_FIELDS = Map.of("enteredAt", "enteredAt", "code", "code");

	private static final Map<String, String> ISSUE_SORT_FIELDS = Map.of("startsAt", "meal.startsAt");

	private static final Set<String> DAMAGE_SORT_FIELDS = Set.of("occurredAt");

	private final EquipmentTypeRepository typeRepository;

	private final EquipmentPurchaseRepository purchaseRepository;

	private final EquipmentPurchaseLineRepository purchaseLineRepository;

	private final EquipmentIssueRepository issueRepository;

	private final EquipmentIssueLineRepository issueLineRepository;

	private final EquipmentReservationRepository reservationRepository;

	private final MealCompensationPriceRepository compensationPriceRepository;

	private final CountReportRepository countReportRepository;

	private final CountLineRepository countLineRepository;

	private final EquipmentDamageHandlingRepository damageRepository;

	private final MealRepository mealRepository;

	private final BusinessSettingsRepository settingsRepository;

	private final CurrentAccount currentAccount;

	private final EntityManager entityManager;

	private final ObjectProvider<Clock> clock;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public EquipmentService(EquipmentTypeRepository typeRepository, EquipmentPurchaseRepository purchaseRepository,
			EquipmentPurchaseLineRepository purchaseLineRepository, EquipmentIssueRepository issueRepository,
			EquipmentIssueLineRepository issueLineRepository, EquipmentReservationRepository reservationRepository,
			MealCompensationPriceRepository compensationPriceRepository, CountReportRepository countReportRepository,
			CountLineRepository countLineRepository, EquipmentDamageHandlingRepository damageRepository,
			MealRepository mealRepository, BusinessSettingsRepository settingsRepository, CurrentAccount currentAccount,
			EntityManager entityManager, ObjectProvider<Clock> clock) {
		this.typeRepository = typeRepository;
		this.purchaseRepository = purchaseRepository;
		this.purchaseLineRepository = purchaseLineRepository;
		this.issueRepository = issueRepository;
		this.issueLineRepository = issueLineRepository;
		this.reservationRepository = reservationRepository;
		this.compensationPriceRepository = compensationPriceRepository;
		this.countReportRepository = countReportRepository;
		this.countLineRepository = countLineRepository;
		this.damageRepository = damageRepository;
		this.mealRepository = mealRepository;
		this.settingsRepository = settingsRepository;
		this.currentAccount = currentAccount;
		this.entityManager = entityManager;
		this.clock = clock;
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<EquipmentTypeView> types(String q, Boolean active, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), TYPE_SORT_FIELDS);
		Page<EquipmentType> types = typeRepository.search(SearchPatterns.contains(q), active, pageable);
		return PageQueries.toResponse(types, EquipmentService::toTypeView);
	}


	@Override
	@Transactional
	public EquipmentTypeView createType(EquipmentTypeInput request) {
		EquipmentType type = new EquipmentType();
		applyType(type, request);
		return toTypeView(typeRepository.save(type));
	}


	@Override
	@Transactional
	public EquipmentTypeView updateType(UUID equipmentTypeId, EquipmentTypeInput request) {
		EquipmentType type = typeRepository.findByIdForUpdate(equipmentTypeId)
				.orElseThrow(EquipmentTypeNotFoundException::new);
		applyType(type, request);
		return toTypeView(typeRepository.save(type));
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<EquipmentStockView> stock(String q, Boolean belowMinimum, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), TYPE_SORT_FIELDS);
		Page<EquipmentType> types = typeRepository.searchStock(SearchPatterns.contains(q), belowMinimum, pageable);
		return PageQueries.toResponse(types, EquipmentService::toStockView);
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<EquipmentPurchaseView> purchases(LocalDate from, LocalDate to, UUID equipmentTypeId,
			PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.desc("enteredAt"), PURCHASE_SORT_FIELDS);
		Page<EquipmentPurchase> purchases = purchaseRepository.search(startOfDay(from == null ? EARLIEST_DATE : from),
				startOfDay((to == null ? LATEST_DATE : to).plusDays(1)), equipmentTypeId, pageable);
		Map<UUID, EquipmentPurchaseView> views = purchaseViews(purchases.getContent()).stream()
				.collect(Collectors.toMap(EquipmentPurchaseView::id, Function.identity()));
		return PageQueries.toResponse(purchases, purchase -> views.get(purchase.getId()));
	}


	@Override
	@Transactional
	public EquipmentPurchaseView purchase(UUID idempotencyKey, EquipmentPurchaseInput request) {
		Set<UUID> typeIds = new TreeSet<>();
		request.lines().forEach(line -> typeIds.add(line.equipmentTypeId()));
		Map<UUID, EquipmentType> types = lockTypes(typeIds);

		// The type locks serialize retries, so a replayed key is seen once the first
		// commit is visible.
		Optional<EquipmentPurchase> replay = purchaseRepository.findByIdempotencyKey(idempotencyKey);
		if (replay.isPresent()) {
			return purchaseViews(List.of(replay.get())).getFirst();
		}

		EquipmentPurchase purchase = new EquipmentPurchase();
		purchase.setCode(PURCHASE_CODE_FORMAT.formatted(purchaseRepository.nextCodeNumber()));
		purchase.setEnteredAt(request.enteredAt());
		purchase.setSupplierName(request.supplierName());
		purchase.setSupplierPhone(request.supplierPhone());
		purchase.setNotes(request.notes());
		purchase.setEnteredBy(currentAccountReference());
		purchase.setIdempotencyKey(idempotencyKey);
		purchaseRepository.save(purchase);

		for (EquipmentPurchaseLineInput lineInput : request.lines()) {
			EquipmentType type = types.get(lineInput.equipmentTypeId());
			EquipmentPurchaseLine line = new EquipmentPurchaseLine();
			line.setReceipt(purchase);
			line.setEquipmentType(type);
			line.setNameSnapshot(type.getName());
			line.setUnitSnapshot(type.getUnit());
			line.setQuantity(lineInput.quantity());
			line.setUnitPrice(lineInput.unitPrice());
			purchaseLineRepository.save(line);
			type.setOwned(type.getOwned() + lineInput.quantity());
			type.setReady(type.getReady() + lineInput.quantity());
		}
		return purchaseViews(List.of(purchase)).getFirst();
	}


	@Override
	@Transactional(readOnly = true)
	public EquipmentPurchaseView purchaseDetail(UUID purchaseId) {
		EquipmentPurchase purchase = purchaseRepository.findById(purchaseId)
				.orElseThrow(EquipmentPurchaseNotFoundException::new);
		return purchaseViews(List.of(purchase)).getFirst();
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<IssueView> issues(LocalDate from, LocalDate to, ApiTypes.EquipmentIssueStatus status,
			PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("meal.startsAt"), ISSUE_SORT_FIELDS);
		DomainTypes.EquipmentIssueStatus issueStatus = status == null
				? null
				: DomainTypes.EquipmentIssueStatus.valueOf(status.name());
		Page<EquipmentIssue> issues = issueRepository.search(startOfDay(from == null ? EARLIEST_DATE : from),
				startOfDay((to == null ? LATEST_DATE : to).plusDays(1)), issueStatus, pageable);
		Map<UUID, IssueView> views = issueViews(issues.getContent()).stream()
				.collect(Collectors.toMap(IssueView::id, Function.identity()));
		return PageQueries.toResponse(issues, issue -> views.get(issue.getId()));
	}


	@Override
	@Transactional
	public IssueView draft(UUID mealId, IssueInput request) {
		Meal meal = mealRepository.findByIdForUpdate(mealId).orElseThrow(EquipmentMealNotFoundException::new);
		Set<UUID> typeIds = new HashSet<>();
		for (IssueLineInput line : request.lines()) {
			if (!typeIds.add(line.equipmentTypeId())) {
				throw new DuplicateEquipmentLineException();
			}
		}
		Optional<EquipmentIssue> existing = issueRepository.findByMealId(mealId);
		if (existing.isPresent() && existing.get().getStatus() != DomainTypes.EquipmentIssueStatus.DRAFT) {
			throw new EquipmentIssueNotDraftException();
		}

		EquipmentIssue issue = existing.orElseGet(() -> {
			EquipmentIssue created = new EquipmentIssue();
			created.setCode(ISSUE_CODE_FORMAT.formatted(issueRepository.nextCodeNumber()));
			created.setMeal(meal);
			created.setStatus(DomainTypes.EquipmentIssueStatus.DRAFT);
			return created;
		});
		issue.setIssuedBy(currentAccountReference());
		Map<UUID, Integer> plannedByType = plannedQuantities(mealId);
		Map<UUID, EquipmentType> types = typeRepository.findByIdIn(typeIds).stream()
				.collect(Collectors.toMap(EquipmentType::getId, Function.identity()));
		if (types.size() != typeIds.size()) {
			throw new EquipmentTypeNotFoundException();
		}

		issueRepository.save(issue);
		if (existing.isPresent()) {
			issueLineRepository.deleteDraftLines(issue.getId());
		}
		for (IssueLineInput lineInput : request.lines()) {
			EquipmentType type = types.get(lineInput.equipmentTypeId());
			EquipmentIssueLine line = new EquipmentIssueLine();
			line.setIssue(issue);
			line.setEquipmentType(type);
			line.setNameSnapshot(type.getName());
			line.setUnitSnapshot(type.getUnit());
			line.setPlannedQuantity(plannedByType.getOrDefault(type.getId(), 0));
			line.setQuantity(lineInput.quantity());
			issueLineRepository.save(line);
		}
		return issueViews(List.of(issue)).getFirst();
	}


	@Override
	@Transactional(readOnly = true)
	public IssueView issueDetail(UUID mealId) {
		EquipmentIssue issue = issueRepository.findByMealId(mealId).orElseThrow(EquipmentIssueNotFoundException::new);
		return issueViews(List.of(issue)).getFirst();
	}


	@Override
	@Transactional
	public IssueView cancelDraft(UUID issueId, UUID idempotencyKey) {
		EquipmentIssue issue = issueRepository.findByIdForUpdate(issueId)
				.orElseThrow(EquipmentIssueNotFoundException::new);
		if (issue.getStatus() == DomainTypes.EquipmentIssueStatus.CANCELLED) {
			return issueViews(List.of(issue)).getFirst();
		}
		if (issue.getStatus() != DomainTypes.EquipmentIssueStatus.DRAFT) {
			throw new EquipmentIssueNotDraftException();
		}
		issue.setStatus(DomainTypes.EquipmentIssueStatus.CANCELLED);
		return issueViews(List.of(issueRepository.save(issue))).getFirst();
	}


	@Override
	@Transactional
	public IssueView issue(UUID issueId, UUID idempotencyKey) {
		EquipmentIssue issue = issueRepository.findByIdForUpdate(issueId)
				.orElseThrow(EquipmentIssueNotFoundException::new);
		if (issue.getStatus() == DomainTypes.EquipmentIssueStatus.ISSUED
				|| issue.getStatus() == DomainTypes.EquipmentIssueStatus.COUNTED) {
			return issueViews(List.of(issue)).getFirst();
		}
		if (issue.getStatus() != DomainTypes.EquipmentIssueStatus.DRAFT) {
			throw new EquipmentIssueNotDraftException();
		}
		Meal meal = issue.getMeal();
		if (meal.getStatus() != MealStatus.PREPARING
				|| !issueRepository.mealHasContractWithStatus(meal.getId(), ContractStatus.ACTIVE)) {
			throw new MealNotReadyForIssueException();
		}

		List<EquipmentIssueLine> lines = issueLineRepository.findByIssueIds(List.of(issueId));
		Map<UUID, EquipmentType> types = lockTypes(equipmentTypeIds(lines));
		OffsetDateTime now = now();
		requireAvailableStock(meal, lines, types, now);
		for (EquipmentIssueLine line : lines) {
			EquipmentType type = types.get(line.getEquipmentType().getId());
			type.setReady(type.getReady() - line.getQuantity());
			type.setInUse(type.getInUse() + line.getQuantity());
		}
		setReservationsIssued(meal.getId(), true);
		issue.setStatus(DomainTypes.EquipmentIssueStatus.ISSUED);
		issue.setIssuedAt(now);
		issue.setIssuedBy(currentAccountReference());
		return issueViews(List.of(issueRepository.save(issue))).getFirst();
	}


	@Override
	@Transactional
	public CountView count(UUID issueId, UUID idempotencyKey, CountInput request) {
		EquipmentIssue issue = issueRepository.findByIdForUpdate(issueId)
				.orElseThrow(EquipmentIssueNotFoundException::new);
		Optional<CountReport> existing = countReportRepository.findByIssueId(issueId);
		if (existing.isPresent() && existing.get().getStatus() == CountReportStatus.CONFIRMED) {
			if (idempotencyKey.equals(existing.get().getIdempotencyKey())) {
				return countView(existing.get());
			}
			throw new EquipmentCountConfirmedException();
		}
		if (issue.getStatus() != DomainTypes.EquipmentIssueStatus.ISSUED) {
			throw new EquipmentIssueNotIssuedException();
		}
		Meal meal = issue.getMeal();
		if (meal.getStatus() != MealStatus.AWAITING_COUNT && meal.getStatus() != MealStatus.CANCELLED) {
			throw new MealNotReadyForCountException();
		}

		List<EquipmentIssueLine> issueLines = issueLineRepository.findByIssueIds(List.of(issueId));
		Map<UUID, CountLineInput> inputsByLine = request.lines().stream()
				.collect(Collectors.toMap(CountLineInput::issueLineId, Function.identity(), (first, second) -> {
					throw new UnknownIssueLineException();
				}));
		if (!inputsByLine.keySet()
				.equals(issueLines.stream().map(EquipmentIssueLine::getId).collect(Collectors.toSet()))) {
			throw new UnknownIssueLineException();
		}

		Map<UUID, Integer> liableByLine = assessLiability(issueLines, inputsByLine);
		Map<UUID, BigDecimal> prices = compensationPrices(meal.getId(), issueLines);

		CountReport report = existing.orElseGet(CountReport::new);
		report.setIssue(issue);
		report.setCountedBy(currentAccountReference());
		report.setCountedAt(request.countedAt());
		report.setStatus(request.confirm() ? CountReportStatus.CONFIRMED : CountReportStatus.DRAFT);
		report.setIdempotencyKey(idempotencyKey);
		countReportRepository.save(report);
		saveCountLines(report, existing.isPresent(), issueLines, inputsByLine, liableByLine, prices);

		if (request.confirm()) {
			applyCountToStock(issueLines, inputsByLine);
			issue.setStatus(DomainTypes.EquipmentIssueStatus.COUNTED);
			if (meal.getStatus() == MealStatus.AWAITING_COUNT) {
				meal.setStatus(MealStatus.AWAITING_SETTLEMENT);
				meal.setStatusUpdatedBy(currentAccountReference());
				meal.setStatusUpdatedAt(now());
			}
			// Returned stock is ready again, so the reservation window (which includes the
			// TS19 cleaning
			// buffer) must count against availability until it ends.
			setReservationsIssued(meal.getId(), false);
		}
		return countView(report);
	}


	@Override
	@Transactional(readOnly = true)
	public CountView countDetail(UUID issueId) {
		return countView(
				countReportRepository.findByIssueId(issueId).orElseThrow(EquipmentCountNotFoundException::new));
	}


	@Override
	@Transactional
	public DamageHandlingView handleDamage(UUID equipmentTypeId, UUID idempotencyKey, DamageHandlingInput request) {
		EquipmentType type = typeRepository.findByIdForUpdate(equipmentTypeId)
				.orElseThrow(EquipmentTypeNotFoundException::new);
		Optional<EquipmentDamageHandling> replay = damageRepository.findByIdempotencyKey(idempotencyKey);
		if (replay.isPresent()) {
			return toDamageView(replay.get());
		}
		if (request.quantity() > type.getDamaged()) {
			throw new DamageQuantityExceededException();
		}

		type.setDamaged(type.getDamaged() - request.quantity());
		switch (request.action()) {
			case RESTORE -> type.setReady(type.getReady() + request.quantity());
			case DISPOSE -> type.setOwned(type.getOwned() - request.quantity());
		}
		EquipmentDamageHandling handling = new EquipmentDamageHandling();
		handling.setEquipmentType(type);
		handling.setQuantity(request.quantity());
		handling.setType(DomainTypes.EquipmentDamageAction.valueOf(request.action().name()));
		handling.setReason(request.reason());
		handling.setOccurredAt(request.occurredAt());
		handling.setRecordedBy(currentAccountReference());
		handling.setIdempotencyKey(idempotencyKey);
		return toDamageView(damageRepository.save(handling));
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<DamageHandlingView> damageHistory(UUID equipmentTypeId, PageQuery page) {
		typeRepository.findById(equipmentTypeId).orElseThrow(EquipmentTypeNotFoundException::new);
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.desc("occurredAt"), DAMAGE_SORT_FIELDS);
		return PageQueries.toResponse(damageRepository.findByEquipmentTypeId(equipmentTypeId, pageable),
				EquipmentService::toDamageView);
	}


	private Map<UUID, Integer> plannedQuantities(UUID mealId) {
		List<EquipmentReservation> reservations = reservationRepository.findByMealIdAndStatusNot(mealId,
				EquipmentReservationStatus.RELEASED);
		if (reservations.isEmpty()) {
			throw new MealEquipmentNotReservedException();
		}
		return reservations.stream()
				.collect(Collectors.groupingBy(reservation -> reservation.getEquipmentType().getId(),
						Collectors.summingInt(EquipmentReservation::getQuantity)));
	}


	private void setReservationsIssued(UUID mealId, boolean issued) {
		reservationRepository.findByMealIdAndStatusNot(mealId, EquipmentReservationStatus.RELEASED)
				.forEach(reservation -> reservation.setIssued(issued));
	}


	private void requireAvailableStock(Meal meal, List<EquipmentIssueLine> lines, Map<UUID, EquipmentType> types,
			OffsetDateTime now) {
		ReservationWindow window = new ReservationWindow(
				meal.getEquipmentStartsAt() == null ? meal.getStartsAt() : meal.getEquipmentStartsAt(),
				meal.getEquipmentEndsAt() == null ? meal.getEndsAt() : meal.getEquipmentEndsAt());
		List<String> shortages = new ArrayList<>();
		for (EquipmentIssueLine line : lines) {
			EquipmentType type = types.get(line.getEquipmentType().getId());
			long reservedByOthers = reservationRepository.quantityReservedByOtherMeals(type.getId(), meal.getId(),
					window, now);
			if (line.getQuantity() > type.getReady() - reservedByOthers) {
				shortages.add(type.getName());
			}
		}
		if (!shortages.isEmpty()) {
			throw new InsufficientEquipmentException(shortages);
		}
	}


	private Map<UUID, Integer> assessLiability(List<EquipmentIssueLine> issueLines,
			Map<UUID, CountLineInput> inputsByLine) {
		BigDecimal exemptLossRate = exemptLossRate();
		return issueLines.stream().collect(Collectors.toMap(EquipmentIssueLine::getId, issueLine -> CompensationPolicy
				.customerLiableQuantity(issueLine.getQuantity(), inputsByLine.get(issueLine.getId()), exemptLossRate)));
	}


	private Map<UUID, BigDecimal> compensationPrices(UUID mealId, List<EquipmentIssueLine> issueLines) {
		Map<UUID, BigDecimal> prices = compensationPriceRepository.findByIdMealIdIn(List.of(mealId)).stream()
				.collect(Collectors.toMap(price -> price.getId().equipmentTypeId(),
						MealCompensationPrice::getUnitPriceSnapshot));
		if (!prices.keySet().containsAll(equipmentTypeIds(issueLines))) {
			throw new CompensationPriceMissingException();
		}
		return prices;
	}


	private void saveCountLines(CountReport report, boolean reportExisted, List<EquipmentIssueLine> issueLines,
			Map<UUID, CountLineInput> inputsByLine, Map<UUID, Integer> liableByLine, Map<UUID, BigDecimal> prices) {
		Map<UUID, CountLine> storedLines = reportExisted
				? countLineRepository.findByCountReportId(report.getId()).stream()
						.collect(Collectors.toMap(line -> line.getIssueLine().getId(), Function.identity()))
				: Map.of();
		for (EquipmentIssueLine issueLine : issueLines) {
			CountLineInput input = inputsByLine.get(issueLine.getId());
			CountLine line = storedLines.getOrDefault(issueLine.getId(), new CountLine());
			line.setCountReport(report);
			line.setIssueLine(issueLine);
			line.setReturnedGood(input.returnedGood());
			line.setDamaged(input.damaged());
			line.setLost(input.lost());
			line.setCustomerLiableQuantity(liableByLine.get(issueLine.getId()));
			line.setCompensationUnitPriceSnapshot(prices.get(issueLine.getEquipmentType().getId()));
			line.setReason(input.reason());
			countLineRepository.save(line);
		}
	}


	private void applyCountToStock(List<EquipmentIssueLine> issueLines, Map<UUID, CountLineInput> inputsByLine) {
		Map<UUID, EquipmentType> types = lockTypes(equipmentTypeIds(issueLines));
		for (EquipmentIssueLine issueLine : issueLines) {
			CountLineInput input = inputsByLine.get(issueLine.getId());
			EquipmentType type = types.get(issueLine.getEquipmentType().getId());
			type.setReady(type.getReady() + input.returnedGood());
			type.setDamaged(type.getDamaged() + input.damaged());
			type.setInUse(type.getInUse() - issueLine.getQuantity());
			type.setOwned(type.getOwned() - input.lost());
		}
	}


	private static Set<UUID> equipmentTypeIds(List<EquipmentIssueLine> lines) {
		return lines.stream().map(line -> line.getEquipmentType().getId()).collect(Collectors.toSet());
	}


	private void applyType(EquipmentType type, EquipmentTypeInput request) {
		if (request.rate() == null && request.basis() != ApiTypes.EquipmentBasis.MANUAL) {
			throw new EquipmentRateRequiredException();
		}
		type.setName(request.name().strip());
		type.setUnit(request.unit().strip());
		type.setBasis(DomainTypes.EquipmentBasis.valueOf(request.basis().name()));
		type.setRate(request.rate());
		type.setReserve(request.reserveRate());
		type.setMinimum(request.minimumQuantity());
		type.setCompensation(request.compensationUnitPrice());
		type.setActive(request.active());
	}


	private Map<UUID, EquipmentType> lockTypes(Collection<UUID> typeIds) {
		Map<UUID, EquipmentType> types = typeRepository.findAllByIdForUpdate(typeIds).stream()
				.collect(Collectors.toMap(EquipmentType::getId, Function.identity()));
		if (types.size() != typeIds.size()) {
			throw new EquipmentTypeNotFoundException();
		}
		return types;
	}


	private BigDecimal exemptLossRate() {
		return settingsRepository.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescIdDesc(now())
				.map(BusinessSettings::getCompensationExemptLossRate).orElse(DEFAULT_EXEMPT_LOSS_RATE);
	}


	private Account currentAccountReference() {
		return entityManager.getReference(Account.class, currentAccount.requireAccountId());
	}


	private OffsetDateTime now() {
		return OffsetDateTime.now(clock.getIfAvailable(Clock::systemUTC));
	}


	private static OffsetDateTime startOfDay(LocalDate date) {
		return date.atStartOfDay(BUSINESS_ZONE).toOffsetDateTime();
	}


	private List<EquipmentPurchaseView> purchaseViews(List<EquipmentPurchase> purchases) {
		Map<UUID, List<EquipmentPurchaseLine>> linesByReceipt = purchaseLineRepository
				.findByReceiptIds(purchases.stream().map(EquipmentPurchase::getId).toList()).stream()
				.collect(Collectors.groupingBy(line -> line.getReceipt().getId()));
		return purchases.stream().map(purchase -> {
			List<EquipmentPurchaseLineView> lines = linesByReceipt.getOrDefault(purchase.getId(), List.of()).stream()
					.map(line -> new EquipmentPurchaseLineView(line.getEquipmentType().getId(), line.getNameSnapshot(),
							line.getUnitSnapshot(), line.getQuantity(), line.getUnitPrice(),
							line.getUnitPrice().multiply(BigDecimal.valueOf(line.getQuantity()))))
					.toList();
			BigDecimal total = lines.stream().map(EquipmentPurchaseLineView::amount).reduce(BigDecimal.ZERO,
					BigDecimal::add);
			return new EquipmentPurchaseView(purchase.getId(), purchase.getCode(), purchase.getEnteredAt(),
					purchase.getSupplierName(), purchase.getSupplierPhone(), purchase.getNotes(),
					purchase.getEnteredBy().getId(), lines, total);
		}).toList();
	}


	private List<IssueView> issueViews(List<EquipmentIssue> issues) {
		List<UUID> issueIds = issues.stream().map(EquipmentIssue::getId).toList();
		Map<UUID, List<EquipmentIssueLine>> linesByIssue = issueLineRepository.findByIssueIds(issueIds).stream()
				.collect(Collectors.groupingBy(line -> line.getIssue().getId()));
		Map<UUID, UUID> reportIdsByIssue = countReportRepository.findByIssueIdIn(issueIds).stream()
				.collect(Collectors.toMap(report -> report.getIssue().getId(), CountReport::getId));
		Map<UUID, Map<UUID, BigDecimal>> pricesByMeal = new HashMap<>();
		compensationPriceRepository
				.findByIdMealIdIn(issues.stream().map(issue -> issue.getMeal().getId()).distinct().toList())
				.forEach(price -> pricesByMeal.computeIfAbsent(price.getId().mealId(), mealId -> new HashMap<>())
						.put(price.getId().equipmentTypeId(), price.getUnitPriceSnapshot()));
		return issues.stream().map(issue -> {
			Map<UUID, BigDecimal> prices = pricesByMeal.getOrDefault(issue.getMeal().getId(), Map.of());
			List<IssueLineView> lines = linesByIssue.getOrDefault(issue.getId(), List.of()).stream()
					.map(line -> new IssueLineView(line.getId(), line.getEquipmentType().getId(),
							line.getNameSnapshot(), line.getUnitSnapshot(), line.getPlannedQuantity(),
							line.getQuantity(), prices.get(line.getEquipmentType().getId())))
					.toList();
			UUID issuedById = issue.getIssuedAt() == null ? null : issue.getIssuedBy().getId();
			return new IssueView(issue.getId(), issue.getMeal().getId(),
					ApiTypes.EquipmentIssueStatus.valueOf(issue.getStatus().name()), issue.getIssuedAt(), issuedById,
					lines, reportIdsByIssue.get(issue.getId()));
		}).toList();
	}


	private CountView countView(CountReport report) {
		List<CountLineView> lines = countLineRepository.findByCountReportId(report.getId()).stream().map(line -> {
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


	private static EquipmentTypeView toTypeView(EquipmentType type) {
		return new EquipmentTypeView(type.getId(), type.getName(), type.getUnit(),
				ApiTypes.EquipmentBasis.valueOf(type.getBasis().name()), type.getRate(), type.getReserve(),
				type.getMinimum(), type.getCompensation(), type.isActive());
	}


	private static EquipmentStockView toStockView(EquipmentType type) {
		return new EquipmentStockView(type.getId(), type.getName(), type.getUnit(), type.getOwned(), type.getReady(),
				type.getInUse(), type.getDamaged(), type.getMinimum(), type.getReady() < type.getMinimum());
	}


	private static DamageHandlingView toDamageView(EquipmentDamageHandling handling) {
		return new DamageHandlingView(handling.getId(), handling.getEquipmentType().getId(),
				ApiTypes.EquipmentDamageAction.valueOf(handling.getType().name()), handling.getQuantity(),
				handling.getReason(), handling.getOccurredAt(), handling.getRecordedBy().getId());
	}
}
