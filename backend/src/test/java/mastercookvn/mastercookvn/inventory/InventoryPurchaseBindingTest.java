package mastercookvn.mastercookvn.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PurchaseFilter;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class InventoryPurchaseBindingTest {
	@Test
	void bindsExistingPurchaseQueryNamesAndInclusiveDates() throws Exception {
		var ingredient = UUID.randomUUID();
		var operations = new PurchaseOperations();
		var mvc = MockMvcBuilders.standaloneSetup(new InventoryController(operations)).build();
		mvc.perform(get("/api/v1/ingredient-purchases").param("from", "2026-11-01").param("to", "2026-11-30")
				.param("q", "50%").param("ingredientId", ingredient.toString())).andExpect(status().isOk());
		assertThat(operations.filter).isEqualTo(
				new PurchaseFilter(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "50%", ingredient));
	}


	@Test
	void omittedFiltersRemainNullAndInvalidDatesAreRejected() throws Exception {
		var operations = new PurchaseOperations();
		var mvc = MockMvcBuilders.standaloneSetup(new InventoryController(operations)).build();
		mvc.perform(get("/api/v1/ingredient-purchases")).andExpect(status().isOk());
		assertThat(operations.filter).isEqualTo(new PurchaseFilter(null, null, null, null));
		mvc.perform(get("/api/v1/ingredient-purchases").param("from", "not-a-date")).andExpect(status().isBadRequest());
	}


	private static final class PurchaseOperations extends ReviewInventoryOperations {
		private PurchaseFilter filter;

		@Override
		public PageResponse<IngredientPurchaseView> purchases(PurchaseFilter value, PageQuery page) {
			filter = value;
			return new PageResponse<>(List.of(), 0, 20, 0, 0, false);
		}
	}
}
