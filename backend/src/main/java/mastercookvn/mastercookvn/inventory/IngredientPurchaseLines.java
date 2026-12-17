package mastercookvn.mastercookvn.inventory;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.catalog.IngredientNotFoundException;
import mastercookvn.mastercookvn.catalog.IngredientRepository;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseLineInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class IngredientPurchaseLines {
	private final IngredientRepository ingredients;

	private final IngredientPurchaseLineRepository lines;

	public IngredientPurchaseLines(IngredientRepository ingredients, IngredientPurchaseLineRepository lines) {
		this.ingredients = ingredients;
		this.lines = lines;
	}


	Map<UUID, Ingredient> resolve(List<IngredientPurchaseLineInput> inputs) {
		Set<UUID> ids = inputs.stream().map(IngredientPurchaseLineInput::ingredientId).collect(Collectors.toSet());
		Map<UUID, Ingredient> found = ingredients.findByIdIn(ids).stream()
				.collect(Collectors.toMap(Ingredient::getId, Function.identity()));
		if (found.size() != ids.size()) {
			throw new IngredientNotFoundException();
		}
		for (IngredientPurchaseLineInput input : inputs) {
			Ingredient ingredient = found.get(input.ingredientId());
			if (!ingredient.getStandardUnit().equals(input.standardUnit().strip())) {
				throw new PurchaseUnitMismatchException(ingredient.getName());
			}
		}
		return found;
	}


	List<IngredientPurchaseLine> save(IngredientPurchase purchase, List<IngredientPurchaseLineInput> inputs,
			Map<UUID, Ingredient> found) {
		return inputs.stream().map(input -> {
			Ingredient ingredient = found.get(input.ingredientId());
			IngredientPurchaseLine line = new IngredientPurchaseLine();
			line.setReceipt(purchase);
			line.setIngredient(ingredient);
			line.setUnitSnapshot(ingredient.getStandardUnit());
			line.setQuantity(input.quantity());
			line.setUnitPrice(input.unitPrice());
			return lines.save(line);
		}).toList();
	}


	void delete(UUID purchaseId) {
		lines.deleteByReceiptId(purchaseId);
	}


	Map<UUID, List<IngredientPurchaseLine>> byPurchase(List<UUID> purchaseIds) {
		if (purchaseIds.isEmpty()) {
			return Map.of();
		}
		return lines.findWithIngredientByReceiptIdIn(purchaseIds).stream()
				.collect(Collectors.groupingBy(line -> line.getReceipt().getId()));
	}


	List<IngredientPurchaseLine> forPurchase(UUID purchaseId) {
		return lines.findWithIngredientByReceiptIdIn(List.of(purchaseId));
	}
}
