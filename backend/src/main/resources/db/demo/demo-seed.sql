BEGIN;

DO $demo$
BEGIN
    PERFORM id FROM catalog_seed_guard WHERE id = 1 FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Missing catalog seed guard; migrate the database first';
    END IF;

    IF EXISTS (SELECT 1 FROM catalog_seed_runs WHERE family = 'homelab-demo') THEN
        IF NOT EXISTS (
            SELECT 1 FROM catalog_seed_runs
            WHERE family = 'homelab-demo' AND version = 'v1'
              AND checksum = repeat('1', 64)
        ) THEN
            RAISE EXCEPTION 'Demo seed marker differs; operator review required';
        END IF;
        RETURN;
    END IF;

    LOCK TABLE dish_categories, ingredients, dishes, recipe_lines, equipment_types
        IN SHARE ROW EXCLUSIVE MODE;
    IF EXISTS (SELECT 1 FROM dish_categories) OR EXISTS (SELECT 1 FROM ingredients)
        OR EXISTS (SELECT 1 FROM dishes) OR EXISTS (SELECT 1 FROM recipe_lines)
        OR EXISTS (SELECT 1 FROM equipment_types) THEN
        RAISE EXCEPTION 'Demo seed requires an empty catalog and equipment types';
    END IF;

    INSERT INTO dish_categories (id, name, sort_order, active) VALUES
        ('d0000000-0000-4000-8000-000000000001', 'Món mẫu', 1, true);
    INSERT INTO ingredients (id, name, standard_unit, current_price, active) VALUES
        ('d0000000-0000-4000-8000-000000000011', 'Gạo mẫu', 'g', 30, true),
        ('d0000000-0000-4000-8000-000000000012', 'Nấm mẫu', 'g', 80, true);
    INSERT INTO dishes (id, category_id, name, description, standard_price, available) VALUES
        ('d0000000-0000-4000-8000-000000000021',
         'd0000000-0000-4000-8000-000000000001', 'Cơm nấm mẫu',
         'Dữ liệu minh họa, không phải báo giá', 150000, true);
    INSERT INTO recipe_lines (dish_id, ingredient_id, standard_quantity) VALUES
        ('d0000000-0000-4000-8000-000000000021', 'd0000000-0000-4000-8000-000000000011', 1000),
        ('d0000000-0000-4000-8000-000000000021', 'd0000000-0000-4000-8000-000000000012', 500);
    INSERT INTO equipment_types
        (id, name, unit, basis, rate, reserve, minimum, compensation, owned, ready, in_use, damaged, active)
    VALUES
        ('d0000000-0000-4000-8000-000000000031', 'Chén mẫu', 'piece', 'PERSON', 1, 0, 10, 10000, 0, 0, 0, 0, true),
        ('d0000000-0000-4000-8000-000000000032', 'Bàn mẫu', 'piece', 'SETUP_TABLE', 1, 0, 1, 500000, 0, 0, 0, 0, true);
    INSERT INTO catalog_seed_runs
        (family, version, checksum, applied_at, category_count, ingredient_count, dish_count, recipe_line_count)
    VALUES ('homelab-demo', 'v1', repeat('1', 64), current_timestamp, 1, 2, 1, 2);
END;
$demo$;

COMMIT;
