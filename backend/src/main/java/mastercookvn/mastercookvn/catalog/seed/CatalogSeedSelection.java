package mastercookvn.mastercookvn.catalog.seed;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashSet;

public final class CatalogSeedSelection {
	public static final String PROPERTY = "app.seed.catalog.datasets";

	private final EnumSet<Part> parts;

	private CatalogSeedSelection(EnumSet<Part> parts) {
		this.parts = EnumSet.copyOf(parts);
	}


	public static CatalogSeedSelection all() {
		return new CatalogSeedSelection(EnumSet.allOf(Part.class));
	}


	public static CatalogSeedSelection parse(String value) {
		if (value == null) {
			return all();
		}
		var selected = new LinkedHashSet<Part>();
		for (var raw : value.split(",", -1)) {
			if (!selected.add(part(raw))) {
				throw new IllegalArgumentException();
			}
		}
		if (selected.isEmpty()) {
			throw new IllegalArgumentException();
		}
		return new CatalogSeedSelection(EnumSet.copyOf(selected));
	}


	private static Part part(String raw) {
		var name = raw.strip();
		return Arrays.stream(Part.values()).filter(part -> part.label.equalsIgnoreCase(name)).findFirst()
				.orElseThrow(IllegalArgumentException::new);
	}


	public boolean includes(Part part) {
		return parts.contains(part);
	}


	public boolean includesAnyBase() {
		return parts.contains(Part.CATALOG) || parts.contains(Part.OPERATIONS) || parts.contains(Part.FOOD_COST);
	}


	@Override
	public boolean equals(Object other) {
		return other instanceof CatalogSeedSelection selection && parts.equals(selection.parts);
	}


	@Override
	public int hashCode() {
		return parts.hashCode();
	}


	public enum Part {
		CATALOG("catalog"), OPERATIONS("operations"), FOOD_COST("foodCost"), SHOWCASE("showcase");
		private final String label;

		Part(String label) {
			this.label = label;
		}
	}
}
