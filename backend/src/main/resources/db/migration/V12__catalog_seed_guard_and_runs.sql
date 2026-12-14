CREATE TABLE catalog_seed_guard (
    id integer PRIMARY KEY CHECK (id = 1)
);

INSERT INTO catalog_seed_guard (id) VALUES (1);

CREATE TABLE catalog_seed_runs (
    family text PRIMARY KEY,
    version text NOT NULL,
    checksum text NOT NULL CHECK (checksum ~ '^[0-9a-f]{64}$'),
    applied_at timestamptz NOT NULL,
    category_count integer NOT NULL CHECK (category_count >= 0),
    ingredient_count integer NOT NULL CHECK (ingredient_count >= 0),
    dish_count integer NOT NULL CHECK (dish_count >= 0),
    recipe_line_count integer NOT NULL CHECK (recipe_line_count >= 0)
);
