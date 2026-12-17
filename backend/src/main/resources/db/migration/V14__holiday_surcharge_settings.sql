ALTER TABLE business_settings
    ADD COLUMN holiday_surcharge_rate numeric(18, 8) NOT NULL DEFAULT 0.10,
    ADD COLUMN tet_surcharge_rate numeric(18, 8) NOT NULL DEFAULT 0.20,
    ADD CONSTRAINT business_settings_holiday_surcharge_nonnegative CHECK (holiday_surcharge_rate >= 0),
    ADD CONSTRAINT business_settings_tet_surcharge_nonnegative CHECK (tet_surcharge_rate >= 0);
