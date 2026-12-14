ALTER TABLE dishes
    ADD COLUMN external_image_url text,
    ADD CONSTRAINT ck_dishes_single_image_source
        CHECK (image_id IS NULL OR external_image_url IS NULL);
