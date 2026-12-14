package mastercookvn.mastercookvn.catalog.seed;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Counts;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static mastercookvn.mastercookvn.catalog.seed.CatalogSeedIds.id;

@Repository
@Profile("seed-catalog")
@ConditionalOnProperty(prefix = "app.seed.catalog", name = "apply", havingValue = "true")
public class CatalogSeedStore {
    private final JdbcTemplate jdbc;

    public CatalogSeedStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void lockGuard() {
        if (!TransactionSynchronizationManager.isActualTransactionActive() || !TransactionSynchronizationManager
                .hasResource(java.util.Objects.requireNonNull(jdbc.getDataSource()))) {
            throw new IllegalStateException("Catalog seed requires a transaction on its JDBC datasource");
        }
        jdbc.execute("SET LOCAL lock_timeout = '10s'");
        var guard = jdbc.queryForList("SELECT id FROM catalog_seed_guard WHERE id = 1 FOR UPDATE", Integer.class);
        if (guard.size() != 1) {
            throw new IllegalStateException("Catalog seed guard is missing");
        }
    }

    public Optional<Run> findRun(String family) {
        return jdbc
                .query("""
                        SELECT version, checksum, category_count, ingredient_count, dish_count, recipe_line_count
                        FROM catalog_seed_runs WHERE family = ?
                        """,
                        (row, index) -> new Run(row.getString("version"), row.getString("checksum"),
                                Counts.builder().categories(row.getInt("category_count"))
                                        .ingredients(row.getInt("ingredient_count")).dishes(row.getInt("dish_count"))
                                        .recipeLines(row.getInt("recipe_line_count")).build()),
                        family)
                .stream().findFirst();
    }

    public void lockCatalog() {
        jdbc.execute("LOCK TABLE dish_categories IN SHARE ROW EXCLUSIVE MODE");
        jdbc.execute("LOCK TABLE ingredients IN SHARE ROW EXCLUSIVE MODE");
        jdbc.execute("LOCK TABLE dishes IN SHARE ROW EXCLUSIVE MODE");
        jdbc.execute("LOCK TABLE recipe_lines IN SHARE ROW EXCLUSIVE MODE");
    }

    public void assertNoCollisions(ValidatedCatalogSeed dataset) {
        assertNoCollisions("dish_categories",
                dataset.categories().stream().map(value -> id("category", value.key())).collect(Collectors.toSet()),
                dataset.categories().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()));
        assertNoCollisions("ingredients",
                dataset.ingredients().stream().map(value -> id("ingredient", value.key())).collect(Collectors.toSet()),
                dataset.ingredients().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()));
        assertNoCollisions("dishes",
                dataset.dishes().stream().map(value -> id("dish", value.key())).collect(Collectors.toSet()),
                dataset.dishes().stream().map(value -> canonical(value.name())).collect(Collectors.toSet()));
    }

    private void assertNoCollisions(String table, Set<UUID> ids, Set<String> names) {
        for (var row : jdbc.queryForList("SELECT id, name FROM " + table)) {
            if (ids.contains(row.get("id")) || names.contains(canonical((String) row.get("name")))) {
                throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.EXISTING_CATALOG_CONFLICT);
            }
        }
    }

    private static String canonical(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFC).replaceAll("(?U)[\\s\\p{javaWhitespace}]+", " ").strip()
                .toLowerCase(Locale.ROOT);
    }

    public void insertCatalog(ValidatedCatalogSeed dataset) {
        for (var category : dataset.categories()) {
            jdbc.update("""
                    INSERT INTO dish_categories (id, version, name, sort_order, active) VALUES (?, 0, ?, ?, ?)
                    """, id("category", category.key()), category.name(), category.sortOrder(), category.active());
        }
        for (var ingredient : dataset.ingredients()) {
            jdbc.update("""
                    INSERT INTO ingredients (id, version, name, standard_unit, current_price, active)
                    VALUES (?, 0, ?, ?, ?, ?)
                    """, id("ingredient", ingredient.key()), ingredient.name(), ingredient.standardUnit(),
                    ingredient.currentPrice(), ingredient.active());
        }
        for (var dish : dataset.dishes()) {
            jdbc.update("""
                    INSERT INTO dishes (id, version, category_id, name, description, image_id,
                    external_image_url, standard_price, available) VALUES (?, 0, ?, ?, ?, NULL, ?, ?, ?)
                    """, id("dish", dish.key()), id("category", dish.categoryKey()), dish.name(), dish.description(),
                    dish.externalImageUrl(), dish.standardPrice(), dish.available());
        }
        for (var dish : dataset.dishes()) {
            for (var recipe : dish.recipe()) {
                jdbc.update("""
                        INSERT INTO recipe_lines (dish_id, ingredient_id, standard_quantity) VALUES (?, ?, ?)
                        """, id("dish", dish.key()), id("ingredient", recipe.ingredientKey()),
                        recipe.standardQuantity());
            }
        }
    }

    public void insertRun(ValidatedCatalogSeed dataset) {
        jdbc.update("""
                INSERT INTO catalog_seed_runs (family, version, checksum, applied_at,
                category_count, ingredient_count, dish_count, recipe_line_count)
                VALUES (?, ?, ?, current_timestamp, ?, ?, ?, ?)
                """, dataset.family(), dataset.version(), dataset.checksum(), dataset.counts().categories(),
                dataset.counts().ingredients(), dataset.counts().dishes(), dataset.counts().recipeLines());
    }

    public record Run(String version, String checksum, Counts counts) {
    }
}
