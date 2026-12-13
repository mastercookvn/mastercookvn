package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.catalog.IngredientNotFoundException;
import mastercookvn.mastercookvn.catalog.IngredientRepository;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseLineInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseLineView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseView;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ingredient purchases. Every change is checked against the inventory period of the purchase month. */
@Service
@Profile("!api-review")
public class IngredientPurchaseService {
	private static final Set<String> SORT_FIELDS = Set.of("enteredAt", "code");

	private static final Sort.Order ENTERED_AT_DESC = Sort.Order.desc("enteredAt");

	private static final DateTimeFormatter CODE_MONTH = DateTimeFormatter.ofPattern("yyyyMM");

	private final IngredientPurchaseRepository purchaseRepository;

	private final IngredientPurchaseLineRepository lineRepository;

	private final IngredientRepository ingredientRepository;

	private final InventoryPeriodService periodService;

	private final InventoryActors actors;

	private final BusinessClock clock;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public IngredientPurchaseService(IngredientPurchaseRepository purchaseRepository,
			IngredientPurchaseLineRepository lineRepository, IngredientRepository ingredientRepository,
			InventoryPeriodService periodService, InventoryActors actors, BusinessClock clock) {
		this.purchaseRepository = purchaseRepository;
		this.lineRepository = lineRepository;
		this.ingredientRepository = ingredientRepository;
		this.periodService = periodService;
		this.actors = actors;
		this.clock = clock;
	}


	@Transactional(readOnly = true)
	public PageResponse<IngredientPurchaseView> purchases(LocalDate from, LocalDate to, String q, UUID ingredientId,
			PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, ENTERED_AT_DESC, SORT_FIELDS);
		Page<IngredientPurchase> found = purchaseRepository.search(from == null ? null : BusinessClock.startOf(from),
				to == null ? null : BusinessClock.startOf(to.plusDays(1)), SearchPatterns.contains(q), ingredientId,
				pageable);
		Map<UUID, List<IngredientPurchaseLine>> lines = linesByPurchase(
				found.getContent().stream().map(IngredientPurchase::getId).toList());
		return PageQueries.toResponse(found,
				purchase -> toView(purchase, lines.getOrDefault(purchase.getId(), List.of())));
	}


	@Transactional(readOnly = true)
	public IngredientPurchaseView purchase(UUID purchaseId) {
		IngredientPurchase purchase = purchaseRepository.findById(purchaseId)
				.orElseThrow(IngredientPurchaseNotFoundException::new);
		return toView(purchase, lineRepository.findWithIngredientByReceiptIdIn(List.of(purchaseId)));
	}


	@Transactional
	public IngredientPurchaseView createPurchase(UUID idempotencyKey, IngredientPurchaseInput request) {
		YearMonth month = BusinessClock.monthOf(request.enteredAt());
		// The period lock also serializes replays of the same request, so the key check below sees a committed twin.
		periodService.lockForPurchaseChange(month);
		var replay = purchaseRepository.findByIdempotencyKey(idempotencyKey);
		if (replay.isPresent()) {
			return purchase(replay.get().getId());
		}
		Map<UUID, Ingredient> ingredients = resolveIngredients(request.lines());
		IngredientPurchase purchase = new IngredientPurchase();
		purchase.setCode(nextCode(month));
		purchase.setEnteredBy(actors.current());
		purchase.setIdempotencyKey(idempotencyKey);
		applyHeader(purchase, request);
		purchaseRepository.save(purchase);
		return toView(purchase, saveLines(purchase, request.lines(), ingredients));
	}


	@Transactional
	public IngredientPurchaseView updatePurchase(UUID purchaseId, IngredientPurchaseInput request) {
		IngredientPurchase purchase = purchaseRepository.findByIdForUpdate(purchaseId)
				.orElseThrow(IngredientPurchaseNotFoundException::new);
		YearMonth original = BusinessClock.monthOf(purchase.getEnteredAt());
		YearMonth target = BusinessClock.monthOf(request.enteredAt());
		// Always lock periods in month order to avoid deadlocks with other writers.
		periodService.lockForPurchaseChange(original.isBefore(target) ? original : target);
		if (!original.equals(target)) {
			periodService.lockForPurchaseChange(original.isBefore(target) ? target : original);
		}
		Map<UUID, Ingredient> ingredients = resolveIngredients(request.lines());
		Account editor = actors.current();
		applyHeader(purchase, request);
		purchase.setUpdatedBy(editor);
		purchase.setUpdatedAt(clock.now());
		lineRepository.deleteByReceiptId(purchase.getId());
		return toView(purchase, saveLines(purchase, request.lines(), ingredients));
	}


	private Map<UUID, Ingredient> resolveIngredients(List<IngredientPurchaseLineInput> lines) {
		Set<UUID> ids = lines.stream().map(IngredientPurchaseLineInput::ingredientId).collect(Collectors.toSet());
		Map<UUID, Ingredient> ingredients = ingredientRepository.findByIdIn(ids).stream()
				.collect(Collectors.toMap(Ingredient::getId, Function.identity()));
		if (ingredients.size() != ids.size()) {
			throw new IngredientNotFoundException();
		}
		for (IngredientPurchaseLineInput line : lines) {
			Ingredient ingredient = ingredients.get(line.ingredientId());
			if (!ingredient.getStandardUnit().equals(line.standardUnit().strip())) {
				throw new PurchaseUnitMismatchException(ingredient.getName());
			}
		}
		return ingredients;
	}


	private List<IngredientPurchaseLine> saveLines(IngredientPurchase purchase, List<IngredientPurchaseLineInput> lines,
			Map<UUID, Ingredient> ingredients) {
		return lines.stream().map(input -> {
			Ingredient ingredient = ingredients.get(input.ingredientId());
			IngredientPurchaseLine line = new IngredientPurchaseLine();
			line.setReceipt(purchase);
			line.setIngredient(ingredient);
			line.setUnitSnapshot(ingredient.getStandardUnit());
			line.setQuantity(input.quantity());
			line.setUnitPrice(input.unitPrice());
			return lineRepository.save(line);
		}).toList();
	}


	private static void applyHeader(IngredientPurchase purchase, IngredientPurchaseInput request) {
		purchase.setEnteredAt(request.enteredAt());
		purchase.setSupplierName(request.supplierName().strip());
		purchase.setSupplierPhone(blankToNull(request.supplierPhone()));
		purchase.setNotes(blankToNull(request.notes()));
	}


	// Runs under the purchase month's period lock, so two purchases of one month cannot take the same number.
	private String nextCode(YearMonth month) {
		String prefix = "PN-" + month.format(CODE_MONTH) + "-";
		List<String> latest = purchaseRepository.findCodesStartingWith(prefix + "%", PageRequest.of(0, 1));
		int next = latest.isEmpty() ? 1 : Integer.parseInt(latest.getFirst().substring(prefix.length())) + 1;
		return prefix + String.format("%04d", next);
	}


	private Map<UUID, List<IngredientPurchaseLine>> linesByPurchase(List<UUID> purchaseIds) {
		if (purchaseIds.isEmpty()) {
			return Map.of();
		}
		return lineRepository.findWithIngredientByReceiptIdIn(purchaseIds).stream()
				.collect(Collectors.groupingBy(line -> line.getReceipt().getId()));
	}


	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}


	private static IngredientPurchaseView toView(IngredientPurchase purchase, List<IngredientPurchaseLine> lines) {
		List<IngredientPurchaseLineView> views = lines.stream().map(line -> {
			Ingredient ingredient = line.getIngredient();
			BigDecimal amount = InventoryValuation.lineAmount(line.getQuantity(), line.getUnitPrice());
			return new IngredientPurchaseLineView(ingredient.getId(), ingredient.getName(), line.getUnitSnapshot(),
					line.getQuantity(), line.getUnitPrice(), amount,
					line.getUnitPrice().compareTo(ingredient.getCurrentPrice()) != 0);
		}).toList();
		BigDecimal total = views.stream().map(IngredientPurchaseLineView::amount).reduce(BigDecimal.ZERO,
				BigDecimal::add);
		return new IngredientPurchaseView(purchase.getId(), purchase.getCode(), purchase.getEnteredAt(),
				purchase.getSupplierName(), purchase.getSupplierPhone(), purchase.getNotes(),
				purchase.getEnteredBy().getId(), purchase.getUpdatedBy() == null ? null : purchase.getUpdatedBy().getId(),
				purchase.getUpdatedAt(), views, total);
	}
}
