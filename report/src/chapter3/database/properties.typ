#import "../../lib/database.typ" as db

#let sql-name(name) = name.replace("_", "_\u{200b}")
#set text(size: 11pt)
#show figure: set block(breakable: true)

#figure(
  db.db-table(
    db.column(sql-name("id"), "integer", "", key: "PK"),
    db.column(
      sql-name("manager_ever_assigned"),
      "boolean",
      "Đã từng phân quyền quản lý",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu account\_administration\_guard],
)

#figure(
  db.db-table(
    db.column(
      sql-name("account_id"),
      "uuid",
      "Tài khoản được phân quyền",
      key: "PK/FK",
    ),
    db.column(sql-name("role_id"), "uuid", "Vai trò được gán", key: "PK/FK"),
  ),
  caption: [Bảng cơ sở dữ liệu account\_roles],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("occurred_at"), "timestamptz", "Thời điểm phát sinh"),
    db.column(
      sql-name("actor_id"),
      "uuid",
      "Người thực hiện; có thể để trống",
      key: "FK",
    ),
    db.column(sql-name("subject_id"), "uuid", "Tài khoản liên quan", key: "FK"),
    db.column(sql-name("action"), "text", "Hành động được ghi nhận"),
  ),
  caption: [Bảng cơ sở dữ liệu account\_security\_events],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("phone"), "text", "Số điện thoại", key: "UQ"),
    db.column(sql-name("password_hash"), "text", "Mật khẩu đã băm"),
    db.column(sql-name("display_name"), "text", "Tên hiển thị"),
    db.column(sql-name("status"), "text", "Trạng thái"),
    db.column(
      sql-name("customer_id"),
      "uuid",
      "Khách hàng liên quan; có thể để trống",
      key: "FK/UQ",
    ),
    db.column(
      sql-name("staff_id"),
      "uuid",
      "Nhân viên liên quan; có thể để trống",
      key: "FK/UQ",
    ),
    db.column(
      sql-name("failed_login_attempts"),
      "integer",
      "Số lần đăng nhập thất bại",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu accounts],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("contract_id"), "uuid", "Hợp đồng liên quan", key: "FK"),
    db.column(
      sql-name("meal_id"),
      "uuid",
      "Bữa tiệc liên quan; duy nhất khi phụ lục đang mở",
      key: "FK/UQ",
    ),
    db.column(sql-name("number"), "text", "Số văn bản", key: "UQ"),
    db.column(sql-name("type"), "text", "Loại thay đổi"),
    db.column(sql-name("content_before"), "text", "Nội dung trước thay đổi"),
    db.column(sql-name("content_after"), "text", "Nội dung sau thay đổi"),
    db.column(sql-name("difference"), "numeric(24,0)", "Chênh lệch giá trị"),
    db.column(sql-name("extra_deposit"), "numeric(24,0)", "Tiền cọc bổ sung"),
    db.column(sql-name("status"), "text", "Trạng thái"),
    db.column(sql-name("created_by_id"), "uuid", "Người tạo", key: "FK"),
    db.column(sql-name("created_at"), "timestamptz", "Thời điểm tạo"),
  ),
  caption: [Bảng cơ sở dữ liệu addenda],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(
      sql-name("storage_key"),
      "text",
      "Khóa đối tượng trong kho lưu trữ",
      key: "UQ",
    ),
    db.column(sql-name("original_name"), "text", "Tên tệp gốc"),
    db.column(sql-name("content_type"), "text", "Loại nội dung tệp"),
    db.column(sql-name("size"), "bigint", "Kích thước tệp tính bằng byte"),
    db.column(
      sql-name("uploaded_by_id"),
      "uuid",
      "Người tải tệp lên",
      key: "FK",
    ),
    db.column(sql-name("uploaded_at"), "timestamptz", "Thời điểm tải tệp lên"),
  ),
  caption: [Bảng cơ sở dữ liệu attachments],
)

#figure(
  db.db-table(
    db.column(
      sql-name("key_hash"),
      "varchar(64)",
      "Giá trị băm của khóa giới hạn",
      key: "PK",
    ),
    db.column(
      sql-name("window_start"),
      "timestamptz",
      "Thời điểm bắt đầu khoảng giới hạn",
      key: "PK",
    ),
    db.column(
      sql-name("request_count"),
      "bigint",
      "Số yêu cầu trong khoảng giới hạn",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu authentication\_rate\_buckets],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(
      sql-name("target_food_cost"),
      "numeric(18,8)",
      "Tỷ lệ chi phí nguyên liệu mục tiêu",
    ),
    db.column(sql-name("tax_rate"), "numeric(18,8)", "Thuế suất"),
    db.column(
      sql-name("recommended_dish_count"),
      "integer",
      "Số món khuyến nghị",
    ),
    db.column(
      sql-name("minimum_deposit_rate"),
      "numeric(18,8)",
      "Tỷ lệ cọc tối thiểu",
    ),
    db.column(
      sql-name("maximum_deposit_rate"),
      "numeric(18,8)",
      "Tỷ lệ cọc tối đa",
    ),
    db.column(
      sql-name("default_equipment_reserve_rate"),
      "numeric(18,8)",
      "Tỷ lệ dự phòng dụng cụ mặc định",
    ),
    db.column(
      sql-name("quotation_validity_days"),
      "integer",
      "Thời hạn hiệu lực báo giá tính theo ngày",
    ),
    db.column(
      sql-name("temporary_hold_hours"),
      "integer",
      "Thời gian giữ chỗ tạm tính theo giờ",
    ),
    db.column(
      sql-name("qr_validity_minutes"),
      "integer",
      "Thời hạn mã QR tính theo phút",
    ),
    db.column(
      sql-name("minimum_advance_booking_days"),
      "integer",
      "Số ngày đặt trước tối thiểu",
    ),
    db.column(
      sql-name("maximum_advance_booking_days"),
      "integer",
      "Số ngày đặt trước tối đa",
    ),
    db.column(
      sql-name("minimum_serving_tables"),
      "integer",
      "Số bàn ăn tối thiểu",
    ),
    db.column(
      sql-name("dish_change_deadline_days"),
      "integer",
      "Hạn đổi món trước ngày tiệc tính theo ngày",
    ),
    db.column(
      sql-name("table_change_deadline_days"),
      "integer",
      "Hạn đổi số bàn trước ngày tiệc tính theo ngày",
    ),
    db.column(
      sql-name("maximum_table_reduction_rate"),
      "numeric(18,8)",
      "Tỷ lệ giảm số bàn tối đa",
    ),
    db.column(
      sql-name("free_delivery_radius_km"),
      "numeric(24,6)",
      "Bán kính miễn phí vận chuyển tính bằng km",
    ),
    db.column(
      sql-name("delivery_fee_per_km"),
      "numeric(24,0)",
      "Phí vận chuyển mỗi km",
    ),
    db.column(
      sql-name("reference_radius_km"),
      "numeric(24,6)",
      "Bán kính tham khảo tính bằng km",
    ),
    db.column(
      sql-name("staff_arrival_before_hours"),
      "integer",
      "Số giờ nhân viên đến trước tiệc",
    ),
    db.column(
      sql-name("equipment_cleaning_buffer_hours"),
      "integer",
      "Thời gian vệ sinh dụng cụ tính theo giờ",
    ),
    db.column(
      sql-name("maximum_working_hours_per_day"),
      "integer",
      "Số giờ làm việc tối đa mỗi ngày",
    ),
    db.column(
      sql-name("minimum_rest_hours_between_shifts"),
      "integer",
      "Số giờ nghỉ tối thiểu giữa các ca",
    ),
    db.column(
      sql-name("setup_tables_per_server"),
      "integer",
      "Số bàn bố trí cho mỗi nhân viên phục vụ",
    ),
    db.column(
      sql-name("serving_tables_per_cook"),
      "integer",
      "Số bàn ăn cho mỗi đầu bếp",
    ),
    db.column(sql-name("minimum_cooks"), "integer", "Số đầu bếp tối thiểu"),
    db.column(
      sql-name("drivers_per_ten_tables"),
      "integer",
      "Số nhân viên vận chuyển cho mười bàn",
    ),
    db.column(
      sql-name("compensation_exempt_loss_rate"),
      "numeric(18,8)",
      "Tỷ lệ hao hụt được miễn bồi thường",
    ),
    db.column(
      sql-name("money_rounding_unit"),
      "numeric(24,0)",
      "Đơn vị làm tròn tiền",
    ),
    db.column(
      sql-name("maximum_failed_login_attempts"),
      "integer",
      "Số lần đăng nhập thất bại tối đa",
    ),
    db.column(sql-name("effective_at"), "timestamptz", "Thời điểm có hiệu lực"),
    db.column(
      sql-name("updated_by_id"),
      "uuid",
      "Người cập nhật gần nhất",
      key: "FK",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu business\_settings],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("number"), "text", "Số văn bản", key: "UQ"),
    db.column(sql-name("order_id"), "uuid", "Đơn tiệc liên quan", key: "FK/UQ"),
    db.column(sql-name("content_snapshot"), "text", "Nội dung đã chốt"),
    db.column(
      sql-name("total_value"),
      "numeric(24,0)",
      "Tổng giá trị hợp đồng",
    ),
    db.column(sql-name("issued_at"), "timestamptz", "Thời điểm phát hành"),
    db.column(sql-name("deposit_deadline"), "timestamptz", "Hạn đặt cọc"),
    db.column(sql-name("status"), "text", "Trạng thái"),
  ),
  caption: [Bảng cơ sở dữ liệu contracts],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(
      sql-name("count_report_id"),
      "uuid",
      "Biên bản kiểm đếm",
      key: "FK",
    ),
    db.column(
      sql-name("issue_line_id"),
      "uuid",
      "Chi tiết xuất dụng cụ được kiểm đếm",
      key: "FK/UQ",
    ),
    db.column(sql-name("returned_good"), "integer", "Số lượng trả lại còn tốt"),
    db.column(sql-name("damaged"), "integer", "Số lượng hư hỏng"),
    db.column(sql-name("lost"), "integer", "Số lượng thất lạc"),
    db.column(
      sql-name("customer_liable_quantity"),
      "integer",
      "Số lượng khách hàng phải bồi thường",
    ),
    db.column(
      sql-name("compensation_unit_price_snapshot"),
      "numeric(24,0)",
      "Đơn giá bồi thường đã chốt",
    ),
    db.column(sql-name("reason"), "text", "Lý do; có thể để trống"),
  ),
  caption: [Bảng cơ sở dữ liệu count\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("issue_id"), "uuid", "Phiếu xuất dụng cụ", key: "FK/UQ"),
    db.column(sql-name("counted_by_id"), "uuid", "Người kiểm đếm", key: "FK"),
    db.column(sql-name("counted_at"), "timestamptz", "Thời điểm kiểm đếm"),
    db.column(sql-name("status"), "text", "Trạng thái"),
    db.column(sql-name("notes"), "text", "Ghi chú; có thể để trống"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Khóa chống xử lý trùng; có thể để trống",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu count\_reports],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("name"), "text", "Tên khách hàng"),
    db.column(sql-name("phone"), "text", "Số điện thoại", key: "UQ"),
    db.column(
      sql-name("contact_address"),
      "text",
      "Địa chỉ liên hệ; có thể để trống",
    ),
    db.column(sql-name("notes"), "text", "Ghi chú; có thể để trống"),
  ),
  caption: [Bảng cơ sở dữ liệu customers],
)

#figure(
  db.db-table(
    db.column(
      sql-name("settings_id"),
      "uuid",
      "Bộ tham số nghiệp vụ",
      key: "PK/FK",
    ),
    db.column(
      sql-name("minimum_days"),
      "integer",
      "Mốc ngày tối thiểu trước tiệc",
      key: "PK",
    ),
    db.column(sql-name("refund_rate"), "numeric(18,8)", "Tỷ lệ hoàn cọc"),
  ),
  caption: [Bảng cơ sở dữ liệu deposit\_refund\_tiers],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("name"), "text", "Tên loại món"),
    db.column(sql-name("sort_order"), "integer", "Thứ tự sắp xếp"),
    db.column(sql-name("active"), "boolean", "Trạng thái hoạt động"),
  ),
  caption: [Bảng cơ sở dữ liệu dish\_categories],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("category_id"), "uuid", "Loại món ăn", key: "FK"),
    db.column(sql-name("name"), "text", "Tên món ăn"),
    db.column(
      sql-name("description"),
      "text",
      "Nội dung mô tả; có thể để trống",
    ),
    db.column(
      sql-name("image_id"),
      "uuid",
      "Tệp ảnh món ăn; có thể để trống",
      key: "FK",
    ),
    db.column(
      sql-name("standard_price"),
      "numeric(24,0)",
      "Đơn giá chuẩn cho bàn ăn 10 suất",
    ),
    db.column(sql-name("available"), "boolean", "Trạng thái phục vụ"),
  ),
  caption: [Bảng cơ sở dữ liệu dishes],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(
      sql-name("contract_id"),
      "uuid",
      "Hợp đồng được xác nhận; có thể để trống",
      key: "FK/UQ",
    ),
    db.column(
      sql-name("addendum_id"),
      "uuid",
      "Phụ lục được xác nhận; có thể để trống",
      key: "FK/UQ",
    ),
    db.column(sql-name("method"), "text", "Phương thức xác nhận"),
    db.column(
      sql-name("confirmed_by_id"),
      "uuid",
      "Tài khoản xác nhận trực tuyến; có thể để trống",
      key: "FK",
    ),
    db.column(sql-name("signer_name"), "text", "Tên người ký"),
    db.column(sql-name("signed_at"), "timestamptz", "Thời điểm ký"),
    db.column(sql-name("recorded_by_id"), "uuid", "Người ghi nhận", key: "FK"),
    db.column(
      sql-name("signed_attachment_id"),
      "uuid",
      "Tệp văn bản đã ký; có thể để trống",
      key: "FK",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu document\_confirmations],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("equipment_type_id"), "uuid", "Loại dụng cụ", key: "FK"),
    db.column(sql-name("quantity"), "integer", "Số lượng"),
    db.column(sql-name("type"), "text", "Hình thức xử lý dụng cụ hư hỏng"),
    db.column(sql-name("reason"), "text", "Lý do"),
    db.column(sql-name("recorded_by_id"), "uuid", "Người ghi nhận", key: "FK"),
    db.column(sql-name("occurred_at"), "timestamptz", "Thời điểm phát sinh"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Khóa chống xử lý trùng; có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu equipment\_damage\_handling],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(
      sql-name("issue_id"),
      "uuid",
      sql-name(
        "Phiếu xuất dụng cụ; duy nhất theo nhóm issue_id, equipment_type_id",
      ),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("equipment_type_id"),
      "uuid",
      sql-name("Loại dụng cụ; duy nhất theo nhóm issue_id, equipment_type_id"),
      key: "FK/UQ",
    ),
    db.column(sql-name("quantity"), "integer", "Số lượng"),
    db.column(sql-name("planned_quantity"), "integer", "Số lượng dự kiến"),
    db.column(
      sql-name("name_snapshot"),
      "text",
      "Tên được lưu tại thời điểm ghi nhận",
    ),
    db.column(
      sql-name("unit_snapshot"),
      "text",
      "Đơn vị được lưu tại thời điểm ghi nhận",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu equipment\_issue\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("code"), "text", "Mã", key: "UQ"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK/UQ"),
    db.column(
      sql-name("issued_by_id"),
      "uuid",
      "Người xuất dụng cụ",
      key: "FK",
    ),
    db.column(
      sql-name("issued_at"),
      "timestamptz",
      "Thời điểm xuất dụng cụ; có thể để trống",
    ),
    db.column(sql-name("status"), "text", "Trạng thái"),
  ),
  caption: [Bảng cơ sở dữ liệu equipment\_issues],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("receipt_id"), "uuid", "Phiếu nhập", key: "FK"),
    db.column(sql-name("equipment_type_id"), "uuid", "Loại dụng cụ", key: "FK"),
    db.column(sql-name("quantity"), "integer", "Số lượng"),
    db.column(sql-name("unit_price"), "numeric(24,0)", "Đơn giá"),
    db.column(
      sql-name("name_snapshot"),
      "text",
      "Tên được lưu tại thời điểm ghi nhận",
    ),
    db.column(
      sql-name("unit_snapshot"),
      "text",
      "Đơn vị được lưu tại thời điểm ghi nhận",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu equipment\_purchase\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("code"), "text", "Mã", key: "UQ"),
    db.column(sql-name("entered_at"), "timestamptz", "Thời điểm nhập"),
    db.column(sql-name("supplier_name"), "text", "Tên nhà cung cấp"),
    db.column(
      sql-name("supplier_phone"),
      "text",
      "Số điện thoại nhà cung cấp; có thể để trống",
    ),
    db.column(sql-name("entered_by_id"), "uuid", "Người nhập", key: "FK"),
    db.column(sql-name("notes"), "text", "Ghi chú; có thể để trống"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Khóa chống xử lý trùng; có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu equipment\_purchases],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK"),
    db.column(sql-name("equipment_type_id"), "uuid", "Loại dụng cụ", key: "FK"),
    db.column(sql-name("quantity"), "integer", "Số lượng"),
    db.column(sql-name("starts_at"), "timestamptz", "Thời điểm bắt đầu"),
    db.column(sql-name("ends_at"), "timestamptz", "Thời điểm kết thúc"),
    db.column(sql-name("status"), "text", "Trạng thái"),
    db.column(
      sql-name("temporary_expires_at"),
      "timestamptz",
      "Thời điểm hết giữ chỗ tạm; có thể để trống",
    ),
    db.column(sql-name("issued"), "boolean", "Đã xuất dụng cụ"),
  ),
  caption: [Bảng cơ sở dữ liệu equipment\_reservations],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("name"), "text", "Tên loại dụng cụ"),
    db.column(sql-name("unit"), "text", "Đơn vị tính"),
    db.column(sql-name("basis"), "text", "Cơ sở tính nhu cầu dụng cụ"),
    db.column(
      sql-name("rate"),
      "numeric(24,6)",
      "Định mức theo cơ sở tính; có thể để trống",
    ),
    db.column(
      sql-name("reserve"),
      "numeric(18,8)",
      "Tỷ lệ dự phòng; có thể để trống",
    ),
    db.column(sql-name("minimum"), "integer", "Số lượng tối thiểu"),
    db.column(
      sql-name("compensation"),
      "numeric(24,0)",
      "Đơn giá bồi thường dụng cụ",
    ),
    db.column(sql-name("owned"), "integer", "Số lượng sở hữu"),
    db.column(sql-name("ready"), "integer", "Số lượng sẵn sàng"),
    db.column(sql-name("in_use"), "integer", "Số lượng đang sử dụng"),
    db.column(sql-name("damaged"), "integer", "Số lượng hư hỏng"),
    db.column(sql-name("active"), "boolean", "Trạng thái hoạt động"),
  ),
  caption: [Bảng cơ sở dữ liệu equipment\_types],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("receipt_id"), "uuid", "Phiếu nhập", key: "FK"),
    db.column(
      sql-name("ingredient_id"),
      "uuid",
      "Nguyên liệu liên quan",
      key: "FK",
    ),
    db.column(
      sql-name("unit_snapshot"),
      "text",
      "Đơn vị được lưu tại thời điểm ghi nhận",
    ),
    db.column(sql-name("quantity"), "numeric(24,6)", "Số lượng"),
    db.column(sql-name("unit_price"), "numeric(24,0)", "Đơn giá"),
  ),
  caption: [Bảng cơ sở dữ liệu ingredient\_purchase\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("code"), "text", "Mã", key: "UQ"),
    db.column(sql-name("entered_at"), "timestamptz", "Thời điểm nhập"),
    db.column(sql-name("supplier_name"), "text", "Tên nhà cung cấp"),
    db.column(
      sql-name("supplier_phone"),
      "text",
      "Số điện thoại nhà cung cấp; có thể để trống",
    ),
    db.column(sql-name("entered_by_id"), "uuid", "Người nhập", key: "FK"),
    db.column(sql-name("notes"), "text", "Ghi chú; có thể để trống"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Khóa chống xử lý trùng; có thể để trống",
      key: "UQ",
    ),
    db.column(
      sql-name("updated_by_id"),
      "uuid",
      "Người cập nhật gần nhất; có thể để trống",
      key: "FK",
    ),
    db.column(
      sql-name("updated_at"),
      "timestamptz",
      "Thời điểm cập nhật gần nhất; có thể để trống",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu ingredient\_purchases],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("name"), "text", "Tên nguyên liệu"),
    db.column(
      sql-name("standard_unit"),
      "text",
      "Đơn vị chuẩn của nguyên liệu",
    ),
    db.column(
      sql-name("current_price"),
      "numeric(24,0)",
      "Đơn giá nguyên liệu hiện hành",
    ),
    db.column(sql-name("active"), "boolean", "Trạng thái hoạt động"),
  ),
  caption: [Bảng cơ sở dữ liệu ingredients],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(
      sql-name("period_id"),
      "uuid",
      sql-name("Kỳ kiểm kê; duy nhất theo nhóm period_id, ingredient_id"),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("ingredient_id"),
      "uuid",
      sql-name(
        "Nguyên liệu liên quan; duy nhất theo nhóm period_id, ingredient_id",
      ),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("opening_quantity"),
      "numeric(24,6)",
      "Số lượng tồn đầu kỳ",
    ),
    db.column(sql-name("opening_value"), "numeric(24,0)", "Giá trị tồn đầu kỳ"),
    db.column(
      sql-name("purchased_quantity"),
      "numeric(24,6)",
      "Số lượng nhập trong kỳ",
    ),
    db.column(
      sql-name("purchased_value"),
      "numeric(24,0)",
      "Giá trị nhập trong kỳ",
    ),
    db.column(
      sql-name("actual_closing_quantity"),
      "numeric(24,6)",
      "Số lượng thực tế tồn cuối kỳ; có thể để trống",
    ),
    db.column(
      sql-name("average_unit_price"),
      "numeric(24,6)",
      "Đơn giá bình quân trong kỳ; có thể để trống",
    ),
    db.column(
      sql-name("closing_value"),
      "numeric(24,0)",
      "Giá trị tồn cuối kỳ; có thể để trống",
    ),
    db.column(
      sql-name("consumption_cost"),
      "numeric(24,0)",
      "Chi phí nguyên liệu tiêu thụ; có thể để trống",
    ),
    db.column(sql-name("notes"), "text", "Ghi chú; có thể để trống"),
  ),
  caption: [Bảng cơ sở dữ liệu inventory\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("period_id"), "uuid", "Kỳ kiểm kê", key: "FK"),
    db.column(sql-name("event_type"), "text", "Loại sự kiện của kỳ kiểm kê"),
    db.column(sql-name("reason"), "text", "Lý do"),
    db.column(sql-name("actor_id"), "uuid", "Người thực hiện", key: "FK"),
    db.column(sql-name("occurred_at"), "timestamptz", "Thời điểm phát sinh"),
    db.column(
      sql-name("idempotency_key"),
      "uuid",
      "Khóa chống xử lý trùng; có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu inventory\_period\_events],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("month"), "date", "Tháng nghiệp vụ", key: "UQ"),
    db.column(sql-name("status"), "text", "Có thể để trống"),
    db.column(
      sql-name("dish_revenue"),
      "numeric(24,0)",
      "Doanh thu món ăn trong kỳ; có thể để trống",
    ),
    db.column(
      sql-name("consumption_cost"),
      "numeric(24,0)",
      "Chi phí nguyên liệu tiêu thụ; có thể để trống",
    ),
    db.column(
      sql-name("actual_food_cost"),
      "numeric(18,8)",
      "Tỷ lệ chi phí nguyên liệu thực tế; có thể để trống",
    ),
    db.column(
      sql-name("ingredient_profit"),
      "numeric(24,0)",
      "Lãi theo nguyên liệu; có thể để trống",
    ),
    db.column(
      sql-name("counted_by_id"),
      "uuid",
      "Người kiểm đếm; có thể để trống",
      key: "FK",
    ),
    db.column(
      sql-name("counted_at"),
      "timestamptz",
      "Thời điểm kiểm đếm; có thể để trống",
    ),
    db.column(
      sql-name("closed_by_id"),
      "uuid",
      "Người chốt; có thể để trống",
      key: "FK",
    ),
    db.column(
      sql-name("closed_at"),
      "timestamptz",
      "Thời điểm chốt; có thể để trống",
    ),
    db.column(
      sql-name("close_idempotency_key"),
      "uuid",
      "Khóa chống chốt kỳ trùng; có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu inventory\_periods],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK/UQ"),
    db.column(sql-name("recorded_by_id"), "uuid", "Người ghi nhận", key: "FK"),
    db.column(sql-name("requested_at"), "timestamptz", "Thời điểm yêu cầu hủy"),
    db.column(sql-name("reason"), "text", "Lý do"),
    db.column(
      sql-name("hours_remaining"),
      "numeric(24,6)",
      "Số giờ còn lại đến bữa tiệc khi yêu cầu hủy",
    ),
    db.column(
      sql-name("refund_basis_deposit"),
      "numeric(24,0)",
      "Tiền cọc làm căn cứ tính hoàn",
    ),
    db.column(
      sql-name("excess_prepayment"),
      "numeric(24,0)",
      "Tiền trả trước vượt phần cọc",
    ),
    db.column(sql-name("refund_rate"), "numeric(18,8)", "Tỷ lệ hoàn cọc"),
    db.column(sql-name("processing_fee"), "numeric(24,0)", "Phí xử lý"),
    db.column(sql-name("refund_amount"), "numeric(24,0)", "Số tiền hoàn"),
    db.column(sql-name("retained_amount"), "numeric(24,0)", "Số tiền giữ lại"),
    db.column(
      sql-name("agreed_additional_charge"),
      "numeric(24,0)",
      "Khoản thu thêm theo thỏa thuận",
    ),
    db.column(
      sql-name("agreement_notes"),
      "text",
      "Nội dung thỏa thuận; có thể để trống",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu meal\_cancellations],
)

#figure(
  db.db-table(
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "PK/FK"),
    db.column(
      sql-name("equipment_type_id"),
      "uuid",
      "Loại dụng cụ",
      key: "PK/FK",
    ),
    db.column(
      sql-name("name_snapshot"),
      "text",
      "Tên được lưu tại thời điểm ghi nhận",
    ),
    db.column(
      sql-name("unit_price_snapshot"),
      "numeric(24,0)",
      "Đơn giá đã chốt",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu meal\_compensation\_prices],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK"),
    db.column(sql-name("dish_id"), "uuid", "Món ăn liên quan", key: "FK"),
    db.column(sql-name("dish_name_snapshot"), "text", "Tên món đã chốt"),
    db.column(
      sql-name("standard_unit_price_snapshot"),
      "numeric(24,0)",
      "Đơn giá món chuẩn đã chốt",
    ),
    db.column(sql-name("notes"), "text", "Ghi chú; có thể để trống"),
  ),
  caption: [Bảng cơ sở dữ liệu meal\_dishes],
)

#figure(
  db.db-table(
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "PK/FK"),
    db.column(sql-name("position"), "text", "Vị trí nhân sự", key: "PK"),
    db.column(sql-name("quantity"), "integer", "Số lượng"),
  ),
  caption: [Bảng cơ sở dữ liệu meal\_planned\_staff],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK/UQ"),
    db.column(sql-name("dish_amount"), "numeric(24,0)", "Tiền món ăn"),
    db.column(sql-name("service_amount"), "numeric(24,0)", "Tiền dịch vụ"),
    db.column(sql-name("delivery_fee"), "numeric(24,0)", "Phí vận chuyển"),
    db.column(sql-name("surcharge"), "numeric(24,0)", "Phụ thu"),
    db.column(
      sql-name("surcharge_reason"),
      "text",
      "Lý do phụ thu; có thể để trống",
    ),
    db.column(sql-name("tax_rate"), "numeric(18,8)", "Thuế suất"),
    db.column(sql-name("tax_amount"), "numeric(24,0)", "Tiền thuế"),
    db.column(
      sql-name("rounding_difference"),
      "numeric(24,0)",
      "Chênh lệch do làm tròn",
    ),
    db.column(
      sql-name("total"),
      "numeric(24,0)",
      "Tổng tiền sau thuế và làm tròn",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu meal\_prices],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK"),
    db.column(sql-name("service_id"), "uuid", "Dịch vụ liên quan", key: "FK"),
    db.column(
      sql-name("name_snapshot"),
      "text",
      "Tên được lưu tại thời điểm ghi nhận",
    ),
    db.column(
      sql-name("unit_snapshot"),
      "text",
      "Đơn vị được lưu tại thời điểm ghi nhận",
    ),
    db.column(sql-name("quantity"), "numeric(24,6)", "Số lượng"),
    db.column(
      sql-name("unit_price_snapshot"),
      "numeric(24,0)",
      "Đơn giá đã chốt",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu meal\_services],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK/UQ"),
    db.column(
      sql-name("current_value"),
      "numeric(24,0)",
      "Giá trị bữa tiệc hiện hành",
    ),
    db.column(
      sql-name("compensation"),
      "numeric(24,0)",
      "Tiền bồi thường dụng cụ",
    ),
    db.column(
      sql-name("post_cancellation_obligation"),
      "numeric(24,0)",
      "Nghĩa vụ thanh toán sau hủy; có thể để trống",
    ),
    db.column(
      sql-name("total_payable"),
      "numeric(24,0)",
      "Tổng số tiền phải thanh toán",
    ),
    db.column(sql-name("status"), "text", "Có thể để trống"),
    db.column(
      sql-name("closed_at"),
      "timestamptz",
      "Thời điểm chốt; có thể để trống",
    ),
    db.column(
      sql-name("closed_by_id"),
      "uuid",
      "Người chốt; có thể để trống",
      key: "FK",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu meal\_settlements],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("order_id"), "uuid", "Đơn tiệc liên quan", key: "FK"),
    db.column(sql-name("event_type"), "text", "Loại tiệc do khách nhập"),
    db.column(sql-name("address"), "text", "Địa chỉ tổ chức"),
    db.column(sql-name("starts_at"), "timestamptz", "Thời điểm bắt đầu"),
    db.column(sql-name("ends_at"), "timestamptz", "Thời điểm kết thúc"),
    db.column(
      sql-name("equipment_starts_at"),
      "timestamptz",
      "Thời điểm bắt đầu giữ dụng cụ; có thể để trống",
    ),
    db.column(
      sql-name("equipment_ends_at"),
      "timestamptz",
      "Thời điểm kết thúc giữ dụng cụ sau vệ sinh; có thể để trống",
    ),
    db.column(
      sql-name("original_serving_tables"),
      "integer",
      "Số bàn ăn ban đầu",
    ),
    db.column(sql-name("serving_tables"), "integer", "Số bàn ăn hiện hành"),
    db.column(sql-name("setup_tables"), "integer", "Số bàn bố trí thực tế"),
    db.column(sql-name("setup_chairs"), "integer", "Số ghế bố trí thực tế"),
    db.column(
      sql-name("contact_name"),
      "text",
      "Tên người liên hệ tại bữa tiệc; có thể để trống",
    ),
    db.column(
      sql-name("contact_phone"),
      "text",
      "Số điện thoại người liên hệ; có thể để trống",
    ),
    db.column(sql-name("status"), "text", "Trạng thái"),
    db.column(
      sql-name("status_updated_by_id"),
      "uuid",
      "Người cập nhật trạng thái; có thể để trống",
      key: "FK",
    ),
    db.column(
      sql-name("status_updated_at"),
      "timestamptz",
      "Thời điểm cập nhật trạng thái; có thể để trống",
    ),
    db.column(sql-name("notes"), "text", "Ghi chú; có thể để trống"),
  ),
  caption: [Bảng cơ sở dữ liệu meals],
)

#figure(
  db.db-table(
    db.column(sql-name("menu_set_id"), "uuid", "Thực đơn gợi ý", key: "PK/FK"),
    db.column(sql-name("dish_id"), "uuid", "Món ăn liên quan", key: "PK/FK"),
    db.column(sql-name("sort_order"), "integer", "Thứ tự sắp xếp"),
  ),
  caption: [Bảng cơ sở dữ liệu menu\_set\_dishes],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("name"), "text", "Tên thực đơn gợi ý"),
    db.column(
      sql-name("description"),
      "text",
      "Nội dung mô tả; có thể để trống",
    ),
    db.column(sql-name("available"), "boolean", "Trạng thái phục vụ"),
  ),
  caption: [Bảng cơ sở dữ liệu menu\_sets],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("code"), "text", "Mã", key: "UQ"),
    db.column(
      sql-name("customer_id"),
      "uuid",
      "Khách hàng liên quan",
      key: "FK",
    ),
    db.column(sql-name("created_by_id"), "uuid", "Người tạo", key: "FK"),
    db.column(sql-name("channel"), "text", "Kênh đặt tiệc"),
    db.column(sql-name("status"), "text", "Trạng thái"),
    db.column(sql-name("created_at"), "timestamptz", "Thời điểm tạo"),
    db.column(
      sql-name("rejection_reason"),
      "text",
      "Lý do từ chối đơn; có thể để trống",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu orders],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(
      sql-name("transaction_id"),
      "uuid",
      sql-name(
        "Giao dịch được phân bổ; duy nhất theo nhóm transaction_id, meal_id",
      ),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("meal_id"),
      "uuid",
      sql-name(
        "Bữa tiệc liên quan; duy nhất theo nhóm transaction_id, meal_id",
      ),
      key: "FK/UQ",
    ),
    db.column(sql-name("amount"), "numeric(24,0)", "Số tiền"),
    db.column(
      sql-name("required_deposit_portion"),
      "numeric(24,0)",
      "Phần tiền thuộc cọc bắt buộc",
    ),
    db.column(
      sql-name("prepayment_portion"),
      "numeric(24,0)",
      "Phần tiền trả trước",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu payment\_allocations],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("contract_id"), "uuid", "Hợp đồng liên quan", key: "FK"),
    db.column(sql-name("type"), "text", "Loại giao dịch thu hoặc hoàn"),
    db.column(sql-name("method"), "text", "Phương thức thanh toán"),
    db.column(sql-name("amount"), "numeric(24,0)", "Số tiền"),
    db.column(sql-name("status"), "text", "Trạng thái"),
    db.column(
      sql-name("reference_code"),
      "text",
      "Mã tham chiếu giao dịch; có thể để trống",
      key: "UQ",
    ),
    db.column(sql-name("occurred_at"), "timestamptz", "Thời điểm phát sinh"),
    db.column(
      sql-name("recorded_by_id"),
      "uuid",
      "Người ghi nhận; có thể để trống",
      key: "FK",
    ),
    db.column(
      sql-name("evidence_attachment_id"),
      "uuid",
      "Tệp chứng từ giao dịch; có thể để trống",
      key: "FK",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu payment\_transactions],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("month"), "date", "Tháng nghiệp vụ", key: "UQ"),
    db.column(
      sql-name("calculation_at"),
      "timestamptz",
      "Mốc tính giá đề xuất",
    ),
    db.column(
      sql-name("from_date"),
      "timestamptz",
      "Thời điểm bắt đầu khoảng dữ liệu tính giá",
    ),
    db.column(
      sql-name("to_date"),
      "timestamptz",
      "Thời điểm kết thúc khoảng dữ liệu tính giá",
    ),
    db.column(sql-name("created_at"), "timestamptz", "Thời điểm tạo"),
    db.column(sql-name("source"), "text", "Nguồn tạo đợt đề xuất"),
    db.column(sql-name("status"), "text", "Trạng thái"),
  ),
  caption: [Bảng cơ sở dữ liệu price\_proposal\_batches],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(
      sql-name("batch_id"),
      "uuid",
      sql-name("Đợt đề xuất giá; duy nhất theo nhóm batch_id, ingredient_id"),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("ingredient_id"),
      "uuid",
      sql-name(
        "Nguyên liệu liên quan; duy nhất theo nhóm batch_id, ingredient_id",
      ),
      key: "FK/UQ",
    ),
    db.column(
      sql-name("previous_price"),
      "numeric(24,0)",
      "Giá nguyên liệu trước đề xuất",
    ),
    db.column(
      sql-name("proposed_price"),
      "numeric(24,0)",
      "Giá nguyên liệu được đề xuất",
    ),
    db.column(
      sql-name("selected_price"),
      "numeric(24,0)",
      "Giá được chọn sau xử lý; có thể để trống",
    ),
    db.column(sql-name("status"), "text", "Có thể để trống"),
    db.column(
      sql-name("processed_by_id"),
      "uuid",
      "Người xử lý đề xuất; có thể để trống",
      key: "FK",
    ),
    db.column(
      sql-name("processed_at"),
      "timestamptz",
      "Thời điểm xử lý đề xuất; có thể để trống",
    ),
    db.column(
      sql-name("decision_idempotency_key"),
      "uuid",
      "Khóa chống xử lý quyết định trùng; có thể để trống",
      key: "UQ",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu price\_proposal\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("dish_id"), "uuid", "Món ăn liên quan", key: "PK/FK"),
    db.column(
      sql-name("ingredient_id"),
      "uuid",
      "Nguyên liệu liên quan",
      key: "PK/FK",
    ),
    db.column(
      sql-name("standard_quantity"),
      "numeric(24,6)",
      "Lượng nguyên liệu cho một bàn ăn chuẩn 10 người",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu recipe\_lines],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("created_at"), "timestamptz", "Thời điểm tạo"),
    db.column(sql-name("account_id"), "uuid", "Tài khoản của phiên", key: "FK"),
    db.column(sql-name("expires_at"), "timestamptz", "Thời điểm hết hiệu lực"),
    db.column(
      sql-name("revoked_at"),
      "timestamptz",
      "Thời điểm thu hồi; có thể để trống",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu refresh\_sessions],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("created_at"), "timestamptz", "Thời điểm tạo"),
    db.column(sql-name("session_id"), "uuid", "Phiên đăng nhập", key: "FK"),
    db.column(
      sql-name("token_hash"),
      "varchar(64)",
      "Giá trị băm của mã phiên",
      key: "UQ",
    ),
    db.column(
      sql-name("consumed_at"),
      "timestamptz",
      "Thời điểm mã đã được sử dụng; có thể để trống",
    ),
  ),
  caption: [Bảng cơ sở dữ liệu refresh\_tokens],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK/UQ"),
    db.column(
      sql-name("customer_id"),
      "uuid",
      "Khách hàng liên quan",
      key: "FK",
    ),
    db.column(sql-name("rating"), "integer", "Điểm đánh giá"),
    db.column(
      sql-name("comment"),
      "text",
      "Nội dung đánh giá; có thể để trống",
    ),
    db.column(sql-name("entered_by_id"), "uuid", "Người nhập", key: "FK"),
    db.column(sql-name("entered_at"), "timestamptz", "Thời điểm nhập"),
  ),
  caption: [Bảng cơ sở dữ liệu reviews],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("code"), "text", "Mã", key: "UQ"),
    db.column(sql-name("name"), "text", "Tên vai trò"),
  ),
  caption: [Bảng cơ sở dữ liệu roles],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("name"), "text", "Tên dịch vụ"),
    db.column(
      sql-name("description"),
      "text",
      "Nội dung mô tả; có thể để trống",
    ),
    db.column(sql-name("unit"), "text", "Đơn vị tính"),
    db.column(sql-name("unit_price"), "numeric(24,0)", "Đơn giá"),
    db.column(sql-name("active"), "boolean", "Trạng thái hoạt động"),
  ),
  caption: [Bảng cơ sở dữ liệu services],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK/UQ"),
    db.column(
      sql-name("distance_km"),
      "numeric(24,6)",
      "Khoảng cách khảo sát dùng tính phí vận chuyển, tính bằng km",
    ),
    db.column(sql-name("notes"), "text", "Ghi chú; có thể để trống"),
    db.column(sql-name("recorded_by_id"), "uuid", "Người ghi nhận", key: "FK"),
    db.column(sql-name("recorded_at"), "timestamptz", "Thời điểm ghi nhận"),
  ),
  caption: [Bảng cơ sở dữ liệu site\_surveys],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("name"), "text", "Tên nhân viên"),
    db.column(sql-name("phone"), "text", "Số điện thoại", key: "UQ"),
    db.column(sql-name("type"), "text", "Loại nhân sự"),
    db.column(sql-name("position"), "text", "Vị trí nhân sự"),
    db.column(sql-name("status"), "text", "Trạng thái"),
  ),
  caption: [Bảng cơ sở dữ liệu staff],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("meal_id"), "uuid", "Bữa tiệc liên quan", key: "FK"),
    db.column(sql-name("staff_id"), "uuid", "Nhân viên liên quan", key: "FK"),
    db.column(sql-name("position"), "text", "Vị trí nhân sự"),
    db.column(
      sql-name("task"),
      "text",
      "Nhiệm vụ được phân công; có thể để trống",
    ),
    db.column(sql-name("starts_at"), "timestamptz", "Thời điểm bắt đầu"),
    db.column(sql-name("ends_at"), "timestamptz", "Thời điểm kết thúc"),
    db.column(sql-name("status"), "text", "Trạng thái"),
    db.column(sql-name("assigned_by_id"), "uuid", "Người phân công", key: "FK"),
  ),
  caption: [Bảng cơ sở dữ liệu staff\_assignments],
)

#figure(
  db.db-table(
    db.column(sql-name("id"), "uuid", "", key: "PK"),
    db.column(sql-name("version"), "bigint", "Phiên bản kiểm soát cập nhật"),
    db.column(sql-name("survey_id"), "uuid", "Phiếu khảo sát", key: "FK"),
    db.column(sql-name("sort_order"), "integer", "Thứ tự sắp xếp"),
    db.column(sql-name("question"), "text", "Câu hỏi khảo sát"),
    db.column(sql-name("answer"), "text", "Câu trả lời khảo sát"),
  ),
  caption: [Bảng cơ sở dữ liệu survey\_answers],
)
