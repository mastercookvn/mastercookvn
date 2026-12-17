package mastercookvn.mastercookvn.catalog.seed;

import java.util.List;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Category;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Counts;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Dish;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Ingredient;

public final class ValidatedCatalogSeed {
	private final CatalogSeedDataset dataset;

	private ValidatedCatalogSeed(CatalogSeedDataset dataset) {
		this.dataset = dataset;
	}


	static ValidatedCatalogSeed from(CatalogSeedDataset dataset) {
		CatalogSeedValidator.check(dataset);
		return new ValidatedCatalogSeed(dataset);
	}


	public String family() {
		return dataset.manifest().family();
	}


	public String version() {
		return dataset.manifest().version();
	}


	public String checksum() {
		return dataset.manifest().datasetChecksum();
	}


	public List<Category> categories() {
		return dataset.catalog().categories();
	}


	public List<Ingredient> ingredients() {
		return dataset.catalog().ingredients();
	}


	public List<Dish> dishes() {
		return dataset.catalog().dishes();
	}


	public Counts counts() {
		return dataset.manifest().counts();
	}
}
