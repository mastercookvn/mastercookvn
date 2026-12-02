CREATE TABLE customers (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    name text NOT NULL,
    phone text NOT NULL UNIQUE,
    contact_address text,
    notes text
);

CREATE TABLE staff (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    name text NOT NULL,
    phone text NOT NULL UNIQUE,
    type text NOT NULL CHECK (type IN ('PERMANENT', 'TEMPORARY')),
    position text NOT NULL CHECK (position IN ('SERVER', 'COOK', 'DRIVER', 'COUNTER')),
    status text NOT NULL
);

CREATE TABLE accounts (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    phone text NOT NULL UNIQUE,
    password_hash text NOT NULL,
    display_name text NOT NULL,
    status text NOT NULL,
    customer_id uuid UNIQUE REFERENCES customers,
    staff_id uuid UNIQUE REFERENCES staff
);

CREATE TABLE roles (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    code text NOT NULL UNIQUE CHECK (code IN (
        'CUSTOMER', 'BRANCH_MANAGER', 'CONSULTANT', 'ACCOUNTANT', 'STOREKEEPER', 'HR_MANAGER'
    )),
    name text NOT NULL
);

CREATE TABLE account_roles (
    account_id uuid NOT NULL REFERENCES accounts,
    role_id uuid NOT NULL REFERENCES roles,
    PRIMARY KEY (account_id, role_id)
);

CREATE TABLE attachments (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    storage_key text NOT NULL UNIQUE,
    original_name text NOT NULL,
    content_type text NOT NULL,
    size bigint NOT NULL CHECK (size >= 0),
    uploaded_by_id uuid NOT NULL REFERENCES accounts,
    uploaded_at timestamptz NOT NULL
);

CREATE TABLE dish_categories (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    name text NOT NULL,
    sort_order integer NOT NULL,
    active boolean NOT NULL
);

CREATE TABLE dishes (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    category_id uuid NOT NULL REFERENCES dish_categories,
    name text NOT NULL,
    description text,
    image_id uuid REFERENCES attachments,
    standard_price numeric(24, 0) NOT NULL CHECK (standard_price > 0),
    available boolean NOT NULL
);

CREATE TABLE ingredients (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    name text NOT NULL,
    standard_unit text NOT NULL,
    current_price numeric(24, 6) NOT NULL CHECK (current_price >= 0),
    active boolean NOT NULL
);

CREATE TABLE services (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    name text NOT NULL,
    description text,
    unit text NOT NULL,
    unit_price numeric(24, 0) NOT NULL CHECK (unit_price >= 0),
    active boolean NOT NULL
);

CREATE TABLE menu_sets (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    name text NOT NULL,
    description text,
    available boolean NOT NULL
);

CREATE TABLE menu_set_dishes (
    menu_set_id uuid NOT NULL REFERENCES menu_sets,
    dish_id uuid NOT NULL REFERENCES dishes,
    sort_order integer NOT NULL,
    PRIMARY KEY (menu_set_id, dish_id)
);

CREATE TABLE recipe_lines (
    dish_id uuid NOT NULL REFERENCES dishes,
    ingredient_id uuid NOT NULL REFERENCES ingredients,
    standard_quantity numeric(24, 6) NOT NULL CHECK (standard_quantity > 0),
    PRIMARY KEY (dish_id, ingredient_id)
);

CREATE TABLE orders (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    code text NOT NULL UNIQUE,
    customer_id uuid NOT NULL REFERENCES customers,
    created_by_id uuid NOT NULL REFERENCES accounts,
    channel text NOT NULL CHECK (channel IN ('ONLINE', 'ON_BEHALF')),
    status text NOT NULL CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'EXPIRED', 'CANCELLED')),
    created_at timestamptz NOT NULL,
    rejection_reason text
);

CREATE TABLE meals (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    order_id uuid NOT NULL REFERENCES orders,
    event_type text NOT NULL,
    address text NOT NULL,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    equipment_starts_at timestamptz,
    equipment_ends_at timestamptz,
    original_serving_tables integer NOT NULL CHECK (original_serving_tables >= 0),
    serving_tables integer NOT NULL CHECK (serving_tables >= 1),
    setup_tables integer NOT NULL CHECK (setup_tables >= 0 AND setup_tables <= serving_tables),
    setup_chairs integer NOT NULL CHECK (setup_chairs >= 0),
    contact_name text,
    contact_phone text,
    status text NOT NULL CHECK (status IN (
        'PLANNED', 'CONFIRMED', 'PREPARING', 'SERVING', 'AWAITING_COUNT',
        'AWAITING_SETTLEMENT', 'COMPLETED', 'CANCELLED'
    )),
    status_updated_by_id uuid REFERENCES accounts,
    status_updated_at timestamptz,
    notes text,
    CHECK (ends_at > starts_at),
    CHECK ((equipment_starts_at IS NULL AND equipment_ends_at IS NULL)
        OR (equipment_starts_at IS NOT NULL AND equipment_ends_at IS NOT NULL
            AND equipment_ends_at > equipment_starts_at))
);

CREATE TABLE meal_planned_staff (
    meal_id uuid NOT NULL REFERENCES meals,
    position text NOT NULL CHECK (position IN ('SERVER', 'COOK', 'DRIVER', 'COUNTER')),
    quantity integer NOT NULL CHECK (quantity >= 0),
    PRIMARY KEY (meal_id, position)
);

CREATE TABLE site_surveys (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL UNIQUE REFERENCES meals,
    distance_km numeric(24, 6) NOT NULL CHECK (distance_km >= 0),
    notes text,
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    recorded_at timestamptz NOT NULL
);

CREATE TABLE survey_answers (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    survey_id uuid NOT NULL REFERENCES site_surveys,
    sort_order integer NOT NULL,
    question text NOT NULL,
    answer text NOT NULL
);

CREATE TABLE meal_dishes (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL REFERENCES meals,
    dish_id uuid NOT NULL REFERENCES dishes,
    dish_name_snapshot text NOT NULL,
    standard_unit_price_snapshot numeric(24, 0) NOT NULL CHECK (standard_unit_price_snapshot > 0),
    notes text
);

CREATE TABLE meal_services (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL REFERENCES meals,
    service_id uuid NOT NULL REFERENCES services,
    name_snapshot text NOT NULL,
    unit_snapshot text NOT NULL,
    quantity numeric(24, 6) NOT NULL CHECK (quantity > 0),
    unit_price_snapshot numeric(24, 0) NOT NULL CHECK (unit_price_snapshot >= 0)
);

CREATE TABLE meal_prices (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL UNIQUE REFERENCES meals,
    dish_amount numeric(24, 0) NOT NULL CHECK (dish_amount >= 0),
    service_amount numeric(24, 0) NOT NULL CHECK (service_amount >= 0),
    delivery_fee numeric(24, 0) NOT NULL CHECK (delivery_fee >= 0),
    surcharge numeric(24, 0) NOT NULL CHECK (surcharge >= 0),
    surcharge_reason text,
    tax_rate numeric(18, 8) NOT NULL CHECK (tax_rate >= 0),
    tax_amount numeric(24, 0) NOT NULL CHECK (tax_amount >= 0),
    rounding_difference numeric(24, 0) NOT NULL,
    total numeric(24, 0) NOT NULL CHECK (total >= 0),
    CHECK (total = dish_amount + service_amount + delivery_fee + surcharge + tax_amount + rounding_difference)
);

CREATE TABLE contracts (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    number text NOT NULL UNIQUE,
    order_id uuid NOT NULL UNIQUE REFERENCES orders,
    content_snapshot text NOT NULL,
    total_value numeric(24, 0) NOT NULL CHECK (total_value >= 0),
    issued_at timestamptz NOT NULL,
    deposit_deadline timestamptz NOT NULL,
    status text NOT NULL CHECK (status IN (
        'AWAITING_CONFIRMATION_AND_DEPOSIT', 'ACTIVE', 'EXPIRED', 'CANCELLED', 'COMPLETED'
    )),
    CHECK (deposit_deadline > issued_at)
);

CREATE TABLE addenda (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    contract_id uuid NOT NULL REFERENCES contracts,
    meal_id uuid NOT NULL REFERENCES meals,
    number text NOT NULL UNIQUE,
    type text NOT NULL,
    content_before text NOT NULL,
    content_after text NOT NULL,
    difference numeric(24, 0) NOT NULL,
    extra_deposit numeric(24, 0) NOT NULL CHECK (extra_deposit >= 0),
    status text NOT NULL CHECK (status IN ('PENDING', 'AWAITING_EXTRA_DEPOSIT', 'APPLIED', 'CANCELLED')),
    created_by_id uuid NOT NULL REFERENCES accounts,
    created_at timestamptz NOT NULL
);

CREATE UNIQUE INDEX addenda_one_open_per_meal ON addenda (meal_id)
    WHERE status IN ('PENDING', 'AWAITING_EXTRA_DEPOSIT');

CREATE TABLE document_confirmations (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    contract_id uuid UNIQUE REFERENCES contracts,
    addendum_id uuid UNIQUE REFERENCES addenda,
    method text NOT NULL CHECK (method IN ('PAPER', 'ONLINE')),
    confirmed_by_id uuid REFERENCES accounts,
    signer_name text NOT NULL,
    signed_at timestamptz NOT NULL,
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    signed_attachment_id uuid REFERENCES attachments,
    CHECK ((contract_id IS NOT NULL) <> (addendum_id IS NOT NULL)),
    CHECK (method <> 'PAPER' OR signed_attachment_id IS NOT NULL),
    CHECK (method <> 'ONLINE' OR confirmed_by_id IS NOT NULL)
);

CREATE TABLE meal_cancellations (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL UNIQUE REFERENCES meals,
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    requested_at timestamptz NOT NULL,
    reason text NOT NULL,
    hours_remaining numeric(24, 6) NOT NULL,
    refund_basis_deposit numeric(24, 0) NOT NULL CHECK (refund_basis_deposit >= 0),
    excess_prepayment numeric(24, 0) NOT NULL CHECK (excess_prepayment >= 0),
    refund_rate numeric(18, 8) NOT NULL CHECK (refund_rate BETWEEN 0 AND 1),
    processing_fee numeric(24, 0) NOT NULL CHECK (processing_fee >= 0),
    refund_amount numeric(24, 0) NOT NULL CHECK (refund_amount >= 0),
    retained_amount numeric(24, 0) NOT NULL CHECK (retained_amount >= 0),
    agreed_additional_charge numeric(24, 0) NOT NULL CHECK (agreed_additional_charge >= 0),
    agreement_notes text
);

CREATE TABLE payment_transactions (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    contract_id uuid NOT NULL REFERENCES contracts,
    type text NOT NULL CHECK (type IN ('PAYMENT', 'REFUND')),
    method text NOT NULL CHECK (method IN ('CASH', 'BANK_TRANSFER', 'ONLINE')),
    amount numeric(24, 0) NOT NULL CHECK (amount > 0),
    status text NOT NULL CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED')),
    reference_code text UNIQUE,
    occurred_at timestamptz NOT NULL,
    recorded_by_id uuid REFERENCES accounts,
    evidence_attachment_id uuid REFERENCES attachments
);

CREATE TABLE payment_allocations (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    transaction_id uuid NOT NULL REFERENCES payment_transactions,
    meal_id uuid NOT NULL REFERENCES meals,
    amount numeric(24, 0) NOT NULL CHECK (amount > 0),
    required_deposit_portion numeric(24, 0) NOT NULL CHECK (required_deposit_portion >= 0),
    prepayment_portion numeric(24, 0) NOT NULL CHECK (prepayment_portion >= 0),
    UNIQUE (transaction_id, meal_id),
    CHECK (required_deposit_portion + prepayment_portion <= amount)
);

CREATE TABLE meal_settlements (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL UNIQUE REFERENCES meals,
    current_value numeric(24, 0) NOT NULL CHECK (current_value >= 0),
    compensation numeric(24, 0) NOT NULL CHECK (compensation >= 0),
    post_cancellation_obligation numeric(24, 0) CHECK (post_cancellation_obligation >= 0),
    total_payable numeric(24, 0) NOT NULL CHECK (total_payable >= 0),
    status text CHECK (status = 'CLOSED'),
    closed_at timestamptz,
    closed_by_id uuid REFERENCES accounts,
    CHECK (total_payable = COALESCE(post_cancellation_obligation, current_value) + compensation),
    CHECK (status IS DISTINCT FROM 'CLOSED' OR (closed_at IS NOT NULL AND closed_by_id IS NOT NULL))
);

CREATE TABLE business_settings (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    target_food_cost numeric(18, 8) NOT NULL CHECK (target_food_cost > 0),
    tax_rate numeric(18, 8) NOT NULL CHECK (tax_rate >= 0),
    recommended_dish_count integer NOT NULL CHECK (recommended_dish_count > 0),
    minimum_deposit_rate numeric(18, 8) NOT NULL CHECK (minimum_deposit_rate BETWEEN 0.5 AND 1),
    maximum_deposit_rate numeric(18, 8) NOT NULL CHECK (maximum_deposit_rate BETWEEN 0.5 AND 1),
    default_equipment_reserve_rate numeric(18, 8) NOT NULL CHECK (default_equipment_reserve_rate >= 0),
    quotation_validity_days integer NOT NULL CHECK (quotation_validity_days > 0),
    temporary_hold_hours integer NOT NULL CHECK (temporary_hold_hours > 0),
    qr_validity_minutes integer NOT NULL CHECK (qr_validity_minutes > 0),
    minimum_advance_booking_days integer NOT NULL CHECK (minimum_advance_booking_days >= 0),
    maximum_advance_booking_days integer NOT NULL CHECK (maximum_advance_booking_days >= 0),
    minimum_serving_tables integer NOT NULL CHECK (minimum_serving_tables >= 1),
    dish_change_deadline_days integer NOT NULL CHECK (dish_change_deadline_days >= 0),
    table_change_deadline_days integer NOT NULL CHECK (table_change_deadline_days >= 0),
    maximum_table_reduction_rate numeric(18, 8) NOT NULL CHECK (maximum_table_reduction_rate BETWEEN 0 AND 1),
    free_delivery_radius_km numeric(24, 6) NOT NULL CHECK (free_delivery_radius_km >= 0),
    delivery_fee_per_km numeric(24, 0) NOT NULL CHECK (delivery_fee_per_km >= 0),
    reference_radius_km numeric(24, 6) NOT NULL CHECK (reference_radius_km >= 0),
    staff_arrival_before_hours integer NOT NULL CHECK (staff_arrival_before_hours >= 0),
    equipment_cleaning_buffer_hours integer NOT NULL CHECK (equipment_cleaning_buffer_hours >= 0),
    maximum_working_hours_per_day integer NOT NULL CHECK (maximum_working_hours_per_day > 0),
    minimum_rest_hours_between_shifts integer NOT NULL CHECK (minimum_rest_hours_between_shifts >= 0),
    setup_tables_per_server integer NOT NULL CHECK (setup_tables_per_server > 0),
    serving_tables_per_cook integer NOT NULL CHECK (serving_tables_per_cook > 0),
    minimum_cooks integer NOT NULL CHECK (minimum_cooks > 0),
    drivers_per_ten_tables integer NOT NULL CHECK (drivers_per_ten_tables >= 0),
    compensation_exempt_loss_rate numeric(18, 8) NOT NULL CHECK (compensation_exempt_loss_rate >= 0),
    money_rounding_unit numeric(24, 0) NOT NULL CHECK (money_rounding_unit > 0),
    maximum_failed_login_attempts integer NOT NULL CHECK (maximum_failed_login_attempts > 0),
    effective_at timestamptz NOT NULL,
    updated_by_id uuid NOT NULL REFERENCES accounts,
    CHECK (minimum_deposit_rate <= maximum_deposit_rate),
    CHECK (minimum_advance_booking_days <= maximum_advance_booking_days)
);

CREATE TABLE deposit_refund_tiers (
    settings_id uuid NOT NULL REFERENCES business_settings,
    minimum_days integer NOT NULL CHECK (minimum_days >= 0),
    refund_rate numeric(18, 8) NOT NULL CHECK (refund_rate BETWEEN 0 AND 1),
    PRIMARY KEY (settings_id, minimum_days)
);

CREATE TABLE ingredient_purchases (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    code text NOT NULL UNIQUE,
    entered_at timestamptz NOT NULL,
    supplier_name text NOT NULL,
    supplier_phone text,
    entered_by_id uuid NOT NULL REFERENCES accounts,
    notes text
);

CREATE TABLE ingredient_purchase_lines (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    receipt_id uuid NOT NULL REFERENCES ingredient_purchases,
    ingredient_id uuid NOT NULL REFERENCES ingredients,
    unit_snapshot text NOT NULL,
    quantity numeric(24, 6) NOT NULL CHECK (quantity > 0),
    unit_price numeric(24, 6) NOT NULL CHECK (unit_price >= 0)
);

CREATE TABLE inventory_periods (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    month date NOT NULL UNIQUE CHECK (EXTRACT(DAY FROM month) = 1),
    status text CHECK (status IN ('AWAITING_CLOSE', 'CLOSED')),
    dish_revenue numeric(24, 0) CHECK (dish_revenue >= 0),
    consumption_cost numeric(24, 0) CHECK (consumption_cost >= 0),
    actual_food_cost numeric(18, 8) CHECK (actual_food_cost >= 0),
    ingredient_profit numeric(24, 0),
    counted_by_id uuid REFERENCES accounts,
    counted_at timestamptz,
    closed_by_id uuid REFERENCES accounts,
    closed_at timestamptz,
    CHECK (dish_revenue IS DISTINCT FROM 0 OR actual_food_cost IS NULL),
    CHECK (status IS DISTINCT FROM 'CLOSED' OR (
        dish_revenue IS NOT NULL AND consumption_cost IS NOT NULL AND ingredient_profit IS NOT NULL
        AND counted_by_id IS NOT NULL AND counted_at IS NOT NULL
        AND closed_by_id IS NOT NULL AND closed_at IS NOT NULL
    ))
);

CREATE TABLE inventory_lines (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    period_id uuid NOT NULL REFERENCES inventory_periods,
    ingredient_id uuid NOT NULL REFERENCES ingredients,
    opening_quantity numeric(24, 6) NOT NULL CHECK (opening_quantity >= 0),
    opening_value numeric(24, 0) NOT NULL CHECK (opening_value >= 0),
    purchased_quantity numeric(24, 6) NOT NULL CHECK (purchased_quantity >= 0),
    purchased_value numeric(24, 0) NOT NULL CHECK (purchased_value >= 0),
    actual_closing_quantity numeric(24, 6) CHECK (
        actual_closing_quantity >= 0 AND actual_closing_quantity <= opening_quantity + purchased_quantity
    ),
    average_unit_price numeric(24, 6) CHECK (average_unit_price >= 0),
    closing_value numeric(24, 0) CHECK (closing_value >= 0),
    consumption_cost numeric(24, 0) CHECK (consumption_cost >= 0),
    notes text,
    UNIQUE (period_id, ingredient_id)
);

CREATE TABLE price_proposal_batches (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    month date NOT NULL UNIQUE CHECK (EXTRACT(DAY FROM month) = 1),
    calculation_at timestamptz NOT NULL,
    from_date timestamptz NOT NULL,
    to_date timestamptz NOT NULL,
    created_at timestamptz NOT NULL,
    source text NOT NULL,
    status text NOT NULL,
    CHECK (from_date < to_date)
);

CREATE TABLE price_proposal_lines (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    batch_id uuid NOT NULL REFERENCES price_proposal_batches,
    ingredient_id uuid NOT NULL REFERENCES ingredients,
    previous_price numeric(24, 6) NOT NULL CHECK (previous_price >= 0),
    proposed_price numeric(24, 6) NOT NULL CHECK (proposed_price >= 0),
    selected_price numeric(24, 6) CHECK (selected_price >= 0),
    status text CHECK (status IN ('ACCEPTED', 'ADJUSTED', 'SKIPPED')),
    processed_by_id uuid REFERENCES accounts,
    processed_at timestamptz,
    UNIQUE (batch_id, ingredient_id),
    CHECK (status IS NULL OR (processed_by_id IS NOT NULL AND processed_at IS NOT NULL)),
    CHECK (status NOT IN ('ACCEPTED', 'ADJUSTED') OR selected_price IS NOT NULL)
);

CREATE TABLE equipment_types (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    name text NOT NULL,
    unit text NOT NULL,
    basis text NOT NULL CHECK (basis IN ('PERSON', 'SETUP_TABLE', 'MEAL', 'MANUAL')),
    rate numeric(24, 6) CHECK (rate >= 0),
    reserve numeric(18, 8) CHECK (reserve >= 0),
    minimum integer NOT NULL CHECK (minimum >= 0),
    compensation numeric(24, 0) NOT NULL CHECK (compensation >= 0),
    owned integer NOT NULL CHECK (owned >= 0),
    ready integer NOT NULL CHECK (ready >= 0),
    in_use integer NOT NULL CHECK (in_use >= 0),
    damaged integer NOT NULL CHECK (damaged >= 0),
    active boolean NOT NULL,
    CHECK (owned::bigint = ready::bigint + in_use::bigint + damaged::bigint)
);

CREATE TABLE equipment_reservations (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL REFERENCES meals,
    equipment_type_id uuid NOT NULL REFERENCES equipment_types,
    quantity integer NOT NULL CHECK (quantity > 0),
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    status text NOT NULL CHECK (status IN ('TEMPORARY', 'CONFIRMED', 'RELEASED')),
    temporary_expires_at timestamptz,
    issued boolean NOT NULL,
    CHECK (ends_at > starts_at),
    CHECK (status <> 'TEMPORARY' OR temporary_expires_at IS NOT NULL)
);

CREATE TABLE meal_compensation_prices (
    meal_id uuid NOT NULL REFERENCES meals,
    equipment_type_id uuid NOT NULL REFERENCES equipment_types,
    name_snapshot text NOT NULL,
    unit_price_snapshot numeric(24, 0) NOT NULL CHECK (unit_price_snapshot >= 0),
    PRIMARY KEY (meal_id, equipment_type_id)
);

CREATE TABLE equipment_purchases (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    code text NOT NULL UNIQUE,
    entered_at timestamptz NOT NULL,
    supplier_name text NOT NULL,
    supplier_phone text,
    entered_by_id uuid NOT NULL REFERENCES accounts
);

CREATE TABLE equipment_purchase_lines (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    receipt_id uuid NOT NULL REFERENCES equipment_purchases,
    equipment_type_id uuid NOT NULL REFERENCES equipment_types,
    quantity integer NOT NULL CHECK (quantity > 0),
    unit_price numeric(24, 0) NOT NULL CHECK (unit_price >= 0)
);

CREATE TABLE equipment_issues (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    code text NOT NULL UNIQUE,
    meal_id uuid NOT NULL UNIQUE REFERENCES meals,
    issued_by_id uuid NOT NULL REFERENCES accounts,
    issued_at timestamptz,
    status text NOT NULL CHECK (status IN ('DRAFT', 'ISSUED', 'COUNTED', 'CANCELLED')),
    CHECK (status NOT IN ('ISSUED', 'COUNTED') OR issued_at IS NOT NULL)
);

CREATE TABLE equipment_issue_lines (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    issue_id uuid NOT NULL REFERENCES equipment_issues,
    equipment_type_id uuid NOT NULL REFERENCES equipment_types,
    quantity integer NOT NULL CHECK (quantity > 0),
    UNIQUE (issue_id, equipment_type_id)
);

CREATE TABLE count_reports (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    issue_id uuid NOT NULL UNIQUE REFERENCES equipment_issues,
    counted_by_id uuid NOT NULL REFERENCES accounts,
    counted_at timestamptz NOT NULL,
    status text NOT NULL,
    notes text
);

CREATE TABLE count_lines (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    count_report_id uuid NOT NULL REFERENCES count_reports,
    issue_line_id uuid NOT NULL UNIQUE REFERENCES equipment_issue_lines,
    returned_good integer NOT NULL CHECK (returned_good >= 0),
    damaged integer NOT NULL CHECK (damaged >= 0),
    lost integer NOT NULL CHECK (lost >= 0),
    customer_liable_quantity integer NOT NULL CHECK (
        customer_liable_quantity >= 0 AND customer_liable_quantity::bigint <= damaged::bigint + lost::bigint
    ),
    compensation_unit_price_snapshot numeric(24, 0) NOT NULL CHECK (compensation_unit_price_snapshot >= 0),
    reason text
);

CREATE TABLE equipment_damage_handling (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    equipment_type_id uuid NOT NULL REFERENCES equipment_types,
    quantity integer NOT NULL CHECK (quantity > 0),
    type text NOT NULL CHECK (type IN ('RESTORE', 'DISPOSE')),
    reason text NOT NULL,
    recorded_by_id uuid NOT NULL REFERENCES accounts,
    occurred_at timestamptz NOT NULL
);

CREATE TABLE staff_assignments (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL REFERENCES meals,
    staff_id uuid NOT NULL REFERENCES staff,
    position text NOT NULL CHECK (position IN ('SERVER', 'COOK', 'DRIVER', 'COUNTER')),
    task text,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    status text NOT NULL,
    assigned_by_id uuid NOT NULL REFERENCES accounts,
    CHECK (ends_at > starts_at)
);

CREATE TABLE reviews (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    meal_id uuid NOT NULL UNIQUE REFERENCES meals,
    customer_id uuid NOT NULL REFERENCES customers,
    rating integer NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment text,
    entered_by_id uuid NOT NULL REFERENCES accounts,
    entered_at timestamptz NOT NULL
);

CREATE INDEX orders_customer_idx ON orders (customer_id);
CREATE INDEX meals_order_idx ON meals (order_id);
CREATE INDEX meals_schedule_idx ON meals (starts_at, ends_at);
CREATE INDEX meal_dishes_meal_idx ON meal_dishes (meal_id);
CREATE INDEX meal_services_meal_idx ON meal_services (meal_id);
CREATE INDEX survey_answers_survey_idx ON survey_answers (survey_id);
CREATE INDEX payment_transactions_contract_idx ON payment_transactions (contract_id);
CREATE INDEX payment_allocations_meal_idx ON payment_allocations (meal_id);
CREATE INDEX ingredient_purchases_entered_idx ON ingredient_purchases (entered_at);
CREATE INDEX ingredient_purchase_lines_receipt_idx ON ingredient_purchase_lines (receipt_id);
CREATE INDEX ingredient_purchase_lines_ingredient_idx ON ingredient_purchase_lines (ingredient_id);
CREATE INDEX equipment_reservations_schedule_idx ON equipment_reservations (equipment_type_id, starts_at, ends_at);
CREATE INDEX equipment_reservations_meal_idx ON equipment_reservations (meal_id);
CREATE INDEX equipment_purchase_lines_receipt_idx ON equipment_purchase_lines (receipt_id);
CREATE INDEX count_lines_report_idx ON count_lines (count_report_id);
CREATE INDEX staff_assignments_schedule_idx ON staff_assignments (staff_id, starts_at, ends_at);
CREATE INDEX staff_assignments_meal_idx ON staff_assignments (meal_id);
