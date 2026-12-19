#import "../../lib/database.typ" as db

#let sql-name(name) = name.replace("_", "_\u{200b}")
#set text(size: 11pt)
#show figure: set block(breakable: true)

#figure(
  db.db-table(
    db.column(sql-name("id"), "integer", "Bắt buộc", key: "PK"),
    db.column(sql-name("manager_ever_assigned"), "boolean", "Bắt buộc"),
  ),
  caption: [account\_administration\_guard],
)

#figure(
  db.db-table(
    db.column(sql-name("account_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("role_id"), "uuid", "Bắt buộc", key: "PK/FK"),
  ),
  caption: [account\_roles],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("occurred_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("actor_id"), "uuid", "Có thể để trống", key: "FK"),
    db.column(sql-name("subject_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("action"), "text", "Bắt buộc"),
  ),
  caption: [account\_security\_events],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("phone"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("password_hash"), "text", "Bắt buộc"),
    db.column(sql-name("display_name"), "text", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
    db.column(sql-name("customer_id"), "uuid", "Có thể để trống", key: "FK/UQ"),
    db.column(sql-name("staff_id"), "uuid", "Có thể để trống", key: "FK/UQ"),
    db.column(sql-name("failed_login_attempts"), "integer", "Bắt buộc"),
  ),
  caption: [accounts],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("contract_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(
      sql-name("meal_id"),
      "uuid",
      "Bắt buộc; duy nhất khi phụ lục đang mở",
      key: "FK/UQ",
    ),
    db.column(sql-name("number"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("type"), "text", "Bắt buộc"),
    db.column(sql-name("content_before"), "text", "Bắt buộc"),
    db.column(sql-name("content_after"), "text", "Bắt buộc"),
    db.column(sql-name("difference"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("extra_deposit"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
    db.column(sql-name("created_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("created_at"), "timestamptz", "Bắt buộc"),
  ),
  caption: [addenda],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("storage_key"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("original_name"), "text", "Bắt buộc"),
    db.column(sql-name("content_type"), "text", "Bắt buộc"),
    db.column(sql-name("size"), "bigint", "Bắt buộc"),
    db.column(sql-name("uploaded_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("uploaded_at"), "timestamptz", "Bắt buộc"),
  ),
  caption: [attachments],
)

#figure(
  db.db-table(
    db.column(sql-name("key_hash"), "varchar(64)", "Bắt buộc", key: "PK"),
    db.column(sql-name("window_start"), "timestamptz", "Bắt buộc", key: "PK"),
    db.column(sql-name("request_count"), "bigint", "Bắt buộc"),
  ),
  caption: [authentication\_rate\_buckets],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("target_food_cost"), "numeric(18,8)", "Bắt buộc"),
    db.column(sql-name("tax_rate"), "numeric(18,8)", "Bắt buộc"),
    db.column(sql-name("recommended_dish_count"), "integer", "Bắt buộc"),
    db.column(sql-name("minimum_deposit_rate"), "numeric(18,8)", "Bắt buộc"),
    db.column(sql-name("maximum_deposit_rate"), "numeric(18,8)", "Bắt buộc"),
    db.column(
      sql-name("default_equipment_reserve_rate"),
      "numeric(18,8)",
      "Bắt buộc",
    ),
    db.column(sql-name("quotation_validity_days"), "integer", "Bắt buộc"),
    db.column(sql-name("temporary_hold_hours"), "integer", "Bắt buộc"),
    db.column(sql-name("qr_validity_minutes"), "integer", "Bắt buộc"),
    db.column(sql-name("minimum_advance_booking_days"), "integer", "Bắt buộc"),
    db.column(sql-name("maximum_advance_booking_days"), "integer", "Bắt buộc"),
    db.column(sql-name("minimum_serving_tables"), "integer", "Bắt buộc"),
    db.column(sql-name("dish_change_deadline_days"), "integer", "Bắt buộc"),
    db.column(sql-name("table_change_deadline_days"), "integer", "Bắt buộc"),
    db.column(
      sql-name("maximum_table_reduction_rate"),
      "numeric(18,8)",
      "Bắt buộc",
    ),
    db.column(sql-name("free_delivery_radius_km"), "numeric(24,6)", "Bắt buộc"),
    db.column(sql-name("delivery_fee_per_km"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("reference_radius_km"), "numeric(24,6)", "Bắt buộc"),
    db.column(sql-name("staff_arrival_before_hours"), "integer", "Bắt buộc"),
    db.column(
      sql-name("equipment_cleaning_buffer_hours"),
      "integer",
      "Bắt buộc",
    ),
    db.column(sql-name("maximum_working_hours_per_day"), "integer", "Bắt buộc"),
    db.column(
      sql-name("minimum_rest_hours_between_shifts"),
      "integer",
      "Bắt buộc",
    ),
    db.column(sql-name("setup_tables_per_server"), "integer", "Bắt buộc"),
    db.column(sql-name("serving_tables_per_cook"), "integer", "Bắt buộc"),
    db.column(sql-name("minimum_cooks"), "integer", "Bắt buộc"),
    db.column(sql-name("drivers_per_ten_tables"), "integer", "Bắt buộc"),
    db.column(
      sql-name("compensation_exempt_loss_rate"),
      "numeric(18,8)",
      "Bắt buộc",
    ),
    db.column(sql-name("money_rounding_unit"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("maximum_failed_login_attempts"), "integer", "Bắt buộc"),
    db.column(sql-name("effective_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("updated_by_id"), "uuid", "Bắt buộc", key: "FK"),
  ),
  caption: [business\_settings],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("number"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("order_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("content_snapshot"), "text", "Bắt buộc"),
    db.column(sql-name("total_value"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("issued_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("deposit_deadline"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
  ),
  caption: [contracts],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("count_report_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("issue_line_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("returned_good"), "integer", "Bắt buộc"),
    db.column(sql-name("damaged"), "integer", "Bắt buộc"),
    db.column(sql-name("lost"), "integer", "Bắt buộc"),
    db.column(sql-name("customer_liable_quantity"), "integer", "Bắt buộc"),
    db.column(
      sql-name("compensation_unit_price_snapshot"),
      "numeric(24,0)",
      "Bắt buộc",
    ),
    db.column(sql-name("reason"), "text", "Có thể để trống"),
  ),
  caption: [count\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("issue_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("counted_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("counted_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
    db.column(sql-name("notes"), "text", "Có thể để trống"),
    db.column(sql-name("idempotency_key"), "uuid", "Có thể để trống"),
  ),
  caption: [count\_reports],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
    db.column(sql-name("phone"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("contact_address"), "text", "Có thể để trống"),
    db.column(sql-name("notes"), "text", "Có thể để trống"),
  ),
  caption: [customers],
)

#figure(
  db.db-table(
    db.column(sql-name("settings_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("minimum_days"), "integer", "Bắt buộc", key: "PK"),
    db.column(sql-name("refund_rate"), "numeric(18,8)", "Bắt buộc"),
  ),
  caption: [deposit\_refund\_tiers],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
    db.column(sql-name("sort_order"), "integer", "Bắt buộc"),
    db.column(sql-name("active"), "boolean", "Bắt buộc"),
  ),
  caption: [dish\_categories],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("category_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
    db.column(sql-name("description"), "text", "Có thể để trống"),
    db.column(sql-name("image_id"), "uuid", "Có thể để trống", key: "FK"),
    db.column(sql-name("standard_price"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("available"), "boolean", "Bắt buộc"),
  ),
  caption: [dishes],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("contract_id"), "uuid", "Có thể để trống", key: "FK/UQ"),
    db.column(sql-name("addendum_id"), "uuid", "Có thể để trống", key: "FK/UQ"),
    db.column(sql-name("method"), "text", "Bắt buộc"),
    db.column(
      sql-name("confirmed_by_id"),
      "uuid",
      "Có thể để trống",
      key: "FK",
    ),
    db.column(sql-name("signer_name"), "text", "Bắt buộc"),
    db.column(sql-name("signed_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("recorded_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(
      sql-name("signed_attachment_id"),
      "uuid",
      "Có thể để trống",
      key: "FK",
    ),
  ),
  caption: [document\_confirmations],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("equipment_type_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("quantity"), "integer", "Bắt buộc"),
    db.column(sql-name("type"), "text", "Bắt buộc"),
    db.column(sql-name("reason"), "text", "Bắt buộc"),
    db.column(sql-name("recorded_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("occurred_at"), "timestamptz", "Bắt buộc"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [equipment\_damage\_handling],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(
      sql-name("issue_id"),
      "uuid",
      sql-name("Bắt buộc; duy nhất theo nhóm issue_id, equipment_type_id"),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("equipment_type_id"),
      "uuid",
      sql-name("Bắt buộc; duy nhất theo nhóm issue_id, equipment_type_id"),
      key: "FK/UQ",
    ),
    db.column(sql-name("quantity"), "integer", "Bắt buộc"),
    db.column(sql-name("planned_quantity"), "integer", "Bắt buộc"),
    db.column(sql-name("name_snapshot"), "text", "Bắt buộc"),
    db.column(sql-name("unit_snapshot"), "text", "Bắt buộc"),
  ),
  caption: [equipment\_issue\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("code"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("issued_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("issued_at"), "timestamptz", "Có thể để trống"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
  ),
  caption: [equipment\_issues],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("receipt_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("equipment_type_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("quantity"), "integer", "Bắt buộc"),
    db.column(sql-name("unit_price"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("name_snapshot"), "text", "Bắt buộc"),
    db.column(sql-name("unit_snapshot"), "text", "Bắt buộc"),
  ),
  caption: [equipment\_purchase\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("code"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("entered_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("supplier_name"), "text", "Bắt buộc"),
    db.column(sql-name("supplier_phone"), "text", "Có thể để trống"),
    db.column(sql-name("entered_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("notes"), "text", "Có thể để trống"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [equipment\_purchases],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("equipment_type_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("quantity"), "integer", "Bắt buộc"),
    db.column(sql-name("starts_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("ends_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
    db.column(
      sql-name("temporary_expires_at"),
      "timestamptz",
      "Có thể để trống",
    ),
    db.column(sql-name("issued"), "boolean", "Bắt buộc"),
  ),
  caption: [equipment\_reservations],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
    db.column(sql-name("unit"), "text", "Bắt buộc"),
    db.column(sql-name("basis"), "text", "Bắt buộc"),
    db.column(sql-name("rate"), "numeric(24,6)", "Có thể để trống"),
    db.column(sql-name("reserve"), "numeric(18,8)", "Có thể để trống"),
    db.column(sql-name("minimum"), "integer", "Bắt buộc"),
    db.column(sql-name("compensation"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("owned"), "integer", "Bắt buộc"),
    db.column(sql-name("ready"), "integer", "Bắt buộc"),
    db.column(sql-name("in_use"), "integer", "Bắt buộc"),
    db.column(sql-name("damaged"), "integer", "Bắt buộc"),
    db.column(sql-name("active"), "boolean", "Bắt buộc"),
  ),
  caption: [equipment\_types],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("receipt_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("ingredient_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("unit_snapshot"), "text", "Bắt buộc"),
    db.column(sql-name("quantity"), "numeric(24,6)", "Bắt buộc"),
    db.column(sql-name("unit_price"), "numeric(24,0)", "Bắt buộc"),
  ),
  caption: [ingredient\_purchase\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("code"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("entered_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("supplier_name"), "text", "Bắt buộc"),
    db.column(sql-name("supplier_phone"), "text", "Có thể để trống"),
    db.column(sql-name("entered_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("notes"), "text", "Có thể để trống"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Có thể để trống",
      key: "UQ",
    ),
    db.column(sql-name("updated_by_id"), "uuid", "Có thể để trống", key: "FK"),
    db.column(sql-name("updated_at"), "timestamptz", "Có thể để trống"),
  ),
  caption: [ingredient\_purchases],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
    db.column(sql-name("standard_unit"), "text", "Bắt buộc"),
    db.column(sql-name("current_price"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("active"), "boolean", "Bắt buộc"),
  ),
  caption: [ingredients],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(
      sql-name("period_id"),
      "uuid",
      sql-name("Bắt buộc; duy nhất theo nhóm period_id, ingredient_id"),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("ingredient_id"),
      "uuid",
      sql-name("Bắt buộc; duy nhất theo nhóm period_id, ingredient_id"),
      key: "FK/UQ",
    ),
    db.column(sql-name("opening_quantity"), "numeric(24,6)", "Bắt buộc"),
    db.column(sql-name("opening_value"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("purchased_quantity"), "numeric(24,6)", "Bắt buộc"),
    db.column(sql-name("purchased_value"), "numeric(24,0)", "Bắt buộc"),
    db.column(
      sql-name("actual_closing_quantity"),
      "numeric(24,6)",
      "Có thể để trống",
    ),
    db.column(
      sql-name("average_unit_price"),
      "numeric(24,6)",
      "Có thể để trống",
    ),
    db.column(sql-name("closing_value"), "numeric(24,0)", "Có thể để trống"),
    db.column(sql-name("consumption_cost"), "numeric(24,0)", "Có thể để trống"),
    db.column(sql-name("notes"), "text", "Có thể để trống"),
  ),
  caption: [inventory\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("period_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("event_type"), "text", "Bắt buộc"),
    db.column(sql-name("reason"), "text", "Bắt buộc"),
    db.column(sql-name("actor_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("occurred_at"), "timestamptz", "Bắt buộc"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [inventory\_period\_events],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("month"), "date", "Bắt buộc", key: "UQ"),
    db.column(sql-name("status"), "text", "Có thể để trống"),
    db.column(sql-name("dish_revenue"), "numeric(24,0)", "Có thể để trống"),
    db.column(sql-name("consumption_cost"), "numeric(24,0)", "Có thể để trống"),
    db.column(sql-name("actual_food_cost"), "numeric(18,8)", "Có thể để trống"),
    db.column(
      sql-name("ingredient_profit"),
      "numeric(24,0)",
      "Có thể để trống",
    ),
    db.column(sql-name("counted_by_id"), "uuid", "Có thể để trống", key: "FK"),
    db.column(sql-name("counted_at"), "timestamptz", "Có thể để trống"),
    db.column(sql-name("closed_by_id"), "uuid", "Có thể để trống", key: "FK"),
    db.column(sql-name("closed_at"), "timestamptz", "Có thể để trống"),
    db.column(
      sql-name("close_idempotency_key"),
      "uuid",
      "Có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [inventory\_periods],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("recorded_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("requested_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("reason"), "text", "Bắt buộc"),
    db.column(sql-name("hours_remaining"), "numeric(24,6)", "Bắt buộc"),
    db.column(sql-name("refund_basis_deposit"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("excess_prepayment"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("refund_rate"), "numeric(18,8)", "Bắt buộc"),
    db.column(sql-name("processing_fee"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("refund_amount"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("retained_amount"), "numeric(24,0)", "Bắt buộc"),
    db.column(
      sql-name("agreed_additional_charge"),
      "numeric(24,0)",
      "Bắt buộc",
    ),
    db.column(sql-name("agreement_notes"), "text", "Có thể để trống"),
  ),
  caption: [meal\_cancellations],
)

#figure(
  db.db-table(
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("equipment_type_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("name_snapshot"), "text", "Bắt buộc"),
    db.column(sql-name("unit_price_snapshot"), "numeric(24,0)", "Bắt buộc"),
  ),
  caption: [meal\_compensation\_prices],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("dish_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("dish_name_snapshot"), "text", "Bắt buộc"),
    db.column(
      sql-name("standard_unit_price_snapshot"),
      "numeric(24,0)",
      "Bắt buộc",
    ),
    db.column(sql-name("notes"), "text", "Có thể để trống"),
  ),
  caption: [meal\_dishes],
)

#figure(
  db.db-table(
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("position"), "text", "Bắt buộc", key: "PK"),
    db.column(sql-name("quantity"), "integer", "Bắt buộc"),
  ),
  caption: [meal\_planned\_staff],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("dish_amount"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("service_amount"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("delivery_fee"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("surcharge"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("surcharge_reason"), "text", "Có thể để trống"),
    db.column(sql-name("tax_rate"), "numeric(18,8)", "Bắt buộc"),
    db.column(sql-name("tax_amount"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("rounding_difference"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("total"), "numeric(24,0)", "Bắt buộc"),
  ),
  caption: [meal\_prices],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("service_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("name_snapshot"), "text", "Bắt buộc"),
    db.column(sql-name("unit_snapshot"), "text", "Bắt buộc"),
    db.column(sql-name("quantity"), "numeric(24,6)", "Bắt buộc"),
    db.column(sql-name("unit_price_snapshot"), "numeric(24,0)", "Bắt buộc"),
  ),
  caption: [meal\_services],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("current_value"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("compensation"), "numeric(24,0)", "Bắt buộc"),
    db.column(
      sql-name("post_cancellation_obligation"),
      "numeric(24,0)",
      "Có thể để trống",
    ),
    db.column(sql-name("total_payable"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Có thể để trống"),
    db.column(sql-name("closed_at"), "timestamptz", "Có thể để trống"),
    db.column(sql-name("closed_by_id"), "uuid", "Có thể để trống", key: "FK"),
  ),
  caption: [meal\_settlements],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("order_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("event_type"), "text", "Bắt buộc"),
    db.column(sql-name("address"), "text", "Bắt buộc"),
    db.column(sql-name("starts_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("ends_at"), "timestamptz", "Bắt buộc"),
    db.column(
      sql-name("equipment_starts_at"),
      "timestamptz",
      "Có thể để trống",
    ),
    db.column(sql-name("equipment_ends_at"), "timestamptz", "Có thể để trống"),
    db.column(sql-name("original_serving_tables"), "integer", "Bắt buộc"),
    db.column(sql-name("serving_tables"), "integer", "Bắt buộc"),
    db.column(sql-name("setup_tables"), "integer", "Bắt buộc"),
    db.column(sql-name("setup_chairs"), "integer", "Bắt buộc"),
    db.column(sql-name("contact_name"), "text", "Có thể để trống"),
    db.column(sql-name("contact_phone"), "text", "Có thể để trống"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
    db.column(
      sql-name("status_updated_by_id"),
      "uuid",
      "Có thể để trống",
      key: "FK",
    ),
    db.column(sql-name("status_updated_at"), "timestamptz", "Có thể để trống"),
    db.column(sql-name("notes"), "text", "Có thể để trống"),
  ),
  caption: [meals],
)

#figure(
  db.db-table(
    db.column(sql-name("menu_set_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("dish_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("sort_order"), "integer", "Bắt buộc"),
  ),
  caption: [menu\_set\_dishes],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
    db.column(sql-name("description"), "text", "Có thể để trống"),
    db.column(sql-name("available"), "boolean", "Bắt buộc"),
  ),
  caption: [menu\_sets],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("code"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("customer_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("created_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("channel"), "text", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
    db.column(sql-name("created_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("rejection_reason"), "text", "Có thể để trống"),
  ),
  caption: [orders],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(
      sql-name("transaction_id"),
      "uuid",
      sql-name("Bắt buộc; duy nhất theo nhóm transaction_id, meal_id"),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("meal_id"),
      "uuid",
      sql-name("Bắt buộc; duy nhất theo nhóm transaction_id, meal_id"),
      key: "FK/UQ",
    ),
    db.column(sql-name("amount"), "numeric(24,0)", "Bắt buộc"),
    db.column(
      sql-name("required_deposit_portion"),
      "numeric(24,0)",
      "Bắt buộc",
    ),
    db.column(sql-name("prepayment_portion"), "numeric(24,0)", "Bắt buộc"),
  ),
  caption: [payment\_allocations],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("contract_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("type"), "text", "Bắt buộc"),
    db.column(sql-name("method"), "text", "Bắt buộc"),
    db.column(sql-name("amount"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
    db.column(sql-name("reference_code"), "text", "Có thể để trống", key: "UQ"),
    db.column(sql-name("occurred_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("recorded_by_id"), "uuid", "Có thể để trống", key: "FK"),
    db.column(
      sql-name("evidence_attachment_id"),
      "uuid",
      "Có thể để trống",
      key: "FK",
    ),
  ),
  caption: [payment\_transactions],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("month"), "date", "Bắt buộc", key: "UQ"),
    db.column(sql-name("calculation_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("from_date"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("to_date"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("created_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("source"), "text", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
  ),
  caption: [price\_proposal\_batches],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(
      sql-name("batch_id"),
      "uuid",
      sql-name("Bắt buộc; duy nhất theo nhóm batch_id, ingredient_id"),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("ingredient_id"),
      "uuid",
      sql-name("Bắt buộc; duy nhất theo nhóm batch_id, ingredient_id"),
      key: "FK/UQ",
    ),
    db.column(sql-name("previous_price"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("proposed_price"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("selected_price"), "numeric(24,0)", "Có thể để trống"),
    db.column(sql-name("status"), "text", "Có thể để trống"),
    db.column(
      sql-name("processed_by_id"),
      "uuid",
      "Có thể để trống",
      key: "FK",
    ),
    db.column(sql-name("processed_at"), "timestamptz", "Có thể để trống"),
    db.column(
      sql-name("decision_idempotency_key"),
      "uuid",
      "Có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [price\_proposal\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("dish_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("ingredient_id"), "uuid", "Bắt buộc", key: "PK/FK"),
    db.column(sql-name("standard_quantity"), "numeric(24,6)", "Bắt buộc"),
  ),
  caption: [recipe\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("created_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("account_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("expires_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("revoked_at"), "timestamptz", "Có thể để trống"),
  ),
  caption: [refresh\_sessions],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("created_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("session_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("token_hash"), "varchar(64)", "Bắt buộc", key: "UQ"),
    db.column(sql-name("consumed_at"), "timestamptz", "Có thể để trống"),
  ),
  caption: [refresh\_tokens],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("customer_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("rating"), "integer", "Bắt buộc"),
    db.column(sql-name("comment"), "text", "Có thể để trống"),
    db.column(sql-name("entered_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("entered_at"), "timestamptz", "Bắt buộc"),
  ),
  caption: [reviews],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("code"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
  ),
  caption: [roles],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
    db.column(sql-name("description"), "text", "Có thể để trống"),
    db.column(sql-name("unit"), "text", "Bắt buộc"),
    db.column(sql-name("unit_price"), "numeric(24,0)", "Bắt buộc"),
    db.column(sql-name("active"), "boolean", "Bắt buộc"),
  ),
  caption: [services],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK/UQ"),
    db.column(sql-name("distance_km"), "numeric(24,6)", "Bắt buộc"),
    db.column(sql-name("notes"), "text", "Có thể để trống"),
    db.column(sql-name("recorded_by_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("recorded_at"), "timestamptz", "Bắt buộc"),
  ),
  caption: [site\_surveys],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("name"), "text", "Bắt buộc"),
    db.column(sql-name("phone"), "text", "Bắt buộc", key: "UQ"),
    db.column(sql-name("type"), "text", "Bắt buộc"),
    db.column(sql-name("position"), "text", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
  ),
  caption: [staff],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("meal_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("staff_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("position"), "text", "Bắt buộc"),
    db.column(sql-name("task"), "text", "Có thể để trống"),
    db.column(sql-name("starts_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("ends_at"), "timestamptz", "Bắt buộc"),
    db.column(sql-name("status"), "text", "Bắt buộc"),
    db.column(sql-name("assigned_by_id"), "uuid", "Bắt buộc", key: "FK"),
  ),
  caption: [staff\_assignments],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "Bắt buộc", key: "PK"),
    db.column(sql-name("version"), "bigint", "Bắt buộc"),
    db.column(sql-name("survey_id"), "uuid", "Bắt buộc", key: "FK"),
    db.column(sql-name("sort_order"), "integer", "Bắt buộc"),
    db.column(sql-name("question"), "text", "Bắt buộc"),
    db.column(sql-name("answer"), "text", "Bắt buộc"),
  ),
  caption: [survey\_answers],
)
