package mastercookvn.mastercookvn.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;

public final class CatalogDtos {
	private CatalogDtos() {
	}
	public record CategoryInput(@NotBlank String name, @NotNull @PositiveOrZero Integer sortOrder,
			@NotNull Boolean active) {
	}
	public record CategoryView(UUID id, String name, int sortOrder, boolean active) {
	}
	@Builder(toBuilder = true)
	public record DishInput(@NotNull UUID categoryId, @NotBlank String name, String description, UUID imageId,
			@Schema(description = "Optional absolute HTTP or HTTPS image URL without credentials. Mutually exclusive with imageId; omit both sources to remove the image on replacement.") String externalImageUrl,
			@Schema(description = "Price in VND for one standard table of 10 servings.") @NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal standardPrice,
			@NotNull Boolean available) {
	}
	@Builder(toBuilder = true)
	public record DishView(UUID id, UUID categoryId, String name, String description, UUID imageId,
			@Schema(description = "Display image URL: the external URL when present, otherwise the attachment URL resolved from storage configuration. Null without an image or when attachment storage configuration or key is missing.") String imageUrl,
			@Schema(description = "Stored external image source, or null for an attachment or no image. External images do not require storage configuration.") String externalImageUrl,
			BigDecimal standardPrice, boolean available,
			@Schema(description = "Only returned by PUT /dishes/{dishId} when the dish is unavailable after the update: menu sets containing the dish, which the same request switches off.") @JsonInclude(JsonInclude.Include.NON_NULL) List<MenuSetReference> affectedMenuSets) {
	}
	public record MenuSetReference(UUID id, String name, boolean available) {
	}
	@Builder(toBuilder = true)
	public record MenuSetInput(@NotBlank String name, String description, @NotEmpty List<@NotNull UUID> dishIds,
			@NotNull Boolean available) {
	}
	public record MenuSetView(UUID id, String name, String description, boolean available, List<DishView> dishes,
			BigDecimal standardPrice) {
	}
	public record IngredientInput(@NotBlank String name, @NotBlank String standardUnit,
			@Schema(description = "Whole VND per standard unit.") @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal currentPrice,
			@NotNull Boolean active) {
	}
	public record IngredientView(UUID id, String name, String standardUnit, BigDecimal currentPrice, boolean active) {
	}
	public record RecipeInput(@NotEmpty List<@NotNull @Valid RecipeLineInput> lines) {
	}
	public record RecipeLineInput(@NotNull UUID ingredientId,
			@NotNull @Positive @Digits(integer = 18, fraction = 6) BigDecimal standardQuantity) {
	}
	public record RecipeLineView(UUID ingredientId, String ingredientName, String standardUnit,
			BigDecimal standardQuantity, BigDecimal currentUnitPrice, BigDecimal estimatedCost) {
	}
	public record RecipeView(UUID dishId, List<RecipeLineView> lines, BigDecimal estimatedCost,
			BigDecimal targetFoodCost, BigDecimal suggestedPrice, BigDecimal currentSellingPrice) {
	}
	public record ServiceInput(@NotBlank String name, String description, @NotBlank String unit,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal unitPrice,
			@NotNull Boolean active) {
	}
	public record ServiceView(UUID id, String name, String description, String unit, BigDecimal unitPrice,
			boolean active) {
	}
}
