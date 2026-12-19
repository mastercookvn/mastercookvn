#import "../../lib/ui.typ" as ui

=== Thiết kế giao diện tổng quan nội bộ

`/admin` tập trung công việc và lịch tiệc cho nhân viên.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Việc cần xử lý], [Thẻ], [Xem các việc cần xử lý và tiệc sắp
      tới.]),

    ui.column([Lịch tiệc], [Thẻ], [Xem lịch, chuyển thời gian và tra ngày âm
      lịch.]),
  ),
  caption: [Đặc tả giao diện tổng quan nội bộ],
)


=== Thiết kế giao diện danh sách đơn đặt tiệc

`/admin/orders` cho tư vấn và kế toán theo dõi đơn.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Danh sách], [Bảng], [Tìm, lọc và mở chi tiết đơn.]),

    ui.column([Đặt hộ], [Biểu mẫu], [Chỉ tư vấn và quản lý được tạo đơn đặt hộ;
      nhập khách, các bữa, món và dịch vụ rồi xem tóm tắt trước khi gửi.]),
  ),
  caption: [Đặc tả giao diện danh sách đơn đặt tiệc],
)


=== Thiết kế giao diện chi tiết đơn

`/admin/orders/[code]` hỗ trợ xem đơn và quyết định nhận toàn đơn.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Các bữa], [Thẻ], [Xem thời gian, địa điểm, quy mô, món, dịch vụ
      và khảo sát từng bữa.]),

    ui.column([Khảo sát địa điểm], [Thẻ], [Nhập và lưu khảo sát theo bữa; đơn đã
      xử lý chỉ cho xem.]),

    ui.column([Khả năng phục vụ], [Thẻ], [Xem kiểm tra dụng cụ và nhân sự.]),

    ui.column([Quyết định nhận đơn], [Nút], [Khi đơn chờ, nhận bị khóa nếu khảo
      sát chưa đủ hoặc thiếu dụng cụ, nhân sự; từ chối không bị khóa bởi các
      điều kiện này. Không có kiểm tra vai trò riêng cho hai nút.]),

    ui.column([Mở hợp đồng], [Liên kết], [Chỉ hiện khi đơn đã có hợp đồng.]),
  ),
  caption: [Đặc tả giao diện chi tiết đơn],
)


=== Thiết kế giao diện danh sách hợp đồng

`/admin/contracts` cho tư vấn và kế toán theo dõi hợp đồng.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Danh sách], [Thẻ], [Tìm và mở hợp đồng.]),

    ui.column([Cần thu và Cần hoàn], [Thẻ], [Kế toán xem các khoản cần thu hoặc
      hoàn; quản lý cơ sở cũng có quyền.]),
  ),
  caption: [Đặc tả giao diện danh sách hợp đồng],
)


=== Thiết kế giao diện chi tiết hợp đồng nội bộ

`/admin/contracts/[number]` hỗ trợ theo dõi và xử lý hợp đồng.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Tổng quan, ký], [Thẻ], [Tư vấn và kế toán xem nội dung, điều kiện
      hiệu lực và thao tác ký.]),

    ui.column([Thu tiền và Quyết toán], [Thẻ], [Kế toán ghi nhận khoản thu và xử
      lý quyết toán.]),

    ui.column([Sửa hợp đồng (phụ lục) và Hủy bữa], [Thẻ], [Tư vấn lập thay đổi
      hoặc chọn bữa hủy; quản lý cơ sở có quyền các thẻ.]),
  ),
  caption: [Đặc tả giao diện chi tiết hợp đồng nội bộ],
)


=== Thiết kế giao diện vận hành bữa

`/admin/meals/[id]` theo dõi và xử lý từng bữa.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Chọn bữa], [Điều hướng], [Chuyển sang bữa khác trong danh sách
      vận hành.]),

    ui.column([Tiến độ], [Thẻ], [Tư vấn và thủ kho theo dõi, chuyển bước và xem
      điều kiện trước khi chuyển.]),

    ui.column([Phân công], [Thẻ], [Nhân sự phân công nhân viên, vị trí và thời
      gian.]),

    ui.column([Xuất dụng cụ và Kiểm đếm], [Thẻ], [Thủ kho ghi số xuất, kiểm đếm
      tốt, hư, mất và phần khách chịu. Quản lý cơ sở có quyền các thẻ.]),
  ),
  caption: [Đặc tả giao diện vận hành bữa],
)


=== Thiết kế giao diện nhân sự

`/admin/staff` quản lý hồ sơ nhân viên; nhân sự và quản lý cơ sở có quyền.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Danh sách], [Bảng], [Tìm nhân viên, xem và sửa hồ sơ.]),

    ui.column([Thao tác hồ sơ], [Nút], [Thêm, ngưng làm hoặc cho đi làm lại; xóa
      bị hạn chế khi đã có lịch sử.]),
  ),
  caption: [Đặc tả giao diện nhân sự],
)


=== Thiết kế giao diện nguyên liệu

`/admin/ingredients` quản lý nhập, kiểm kê và giá nguyên liệu.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Phiếu nhập và Kiểm kê], [Thẻ], [Thủ kho chọn tháng, nhập phiếu và
      kiểm kê.]),

    ui.column([Chốt kỳ], [Thẻ], [Kế toán xem và xử lý kỳ nguyên liệu.]),

    ui.column([Đề xuất giá và Danh mục], [Thẻ], [Quản lý cơ sở xem đề xuất, sửa
      thông tin và trạng thái nguyên liệu.]),
  ),
  caption: [Đặc tả giao diện nguyên liệu],
)


=== Thiết kế giao diện dụng cụ

`/admin/equipment` hỗ trợ thủ kho theo dõi và xử lý dụng cụ.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Tồn kho], [Thẻ], [Xem số lượng và mức tồn dụng cụ.]),

    ui.column([Nhập mua], [Thẻ], [Lập phiếu nhập với dụng cụ, số lượng và đơn
      giá.]),

    ui.column([Đồ hư], [Thẻ], [Xử lý dụng cụ hư và xem lịch sử.]),

    ui.column([Danh mục], [Thẻ], [Xem danh mục; quản lý cơ sở sửa và đổi trạng
      thái sử dụng.]),
  ),
  caption: [Đặc tả giao diện dụng cụ],
)


=== Thiết kế giao diện thực đơn và dịch vụ nội bộ

`/admin/catalog` dành cho quản lý cơ sở quản lý danh mục.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Món, định lượng], [Thẻ], [Thêm, sửa món và định lượng; ngưng hoặc
      phục vụ lại, xóa theo lịch sử.]),

    ui.column([Set thực đơn], [Thẻ], [Quản lý set và các món trong set.]),

    ui.column([Dịch vụ], [Thẻ], [Quản lý thông tin và trạng thái dịch vụ.]),
  ),
  caption: [Đặc tả giao diện thực đơn và dịch vụ nội bộ],
)


=== Thiết kế giao diện báo cáo

`/admin/reports` trình bày số liệu theo vai trò.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Doanh thu, food cost], [Thẻ], [Kế toán xem báo cáo doanh thu và
      chi phí.]),

    ui.column([Dụng cụ], [Thẻ], [Thủ kho xem báo cáo và lọc loại dưới ngưỡng;
      quản lý cơ sở có quyền cả hai thẻ.]),
  ),
  caption: [Đặc tả giao diện báo cáo],
)


=== Thiết kế giao diện cài đặt

`/admin/settings` quản lý mật khẩu và thiết lập nội bộ.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]


#figure(
  ui.ui-table(
    ui.column([Mật khẩu của tôi], [Thẻ], [Nhân viên đổi mật khẩu; hệ thống kết
      thúc phiên sau khi đổi.]),

    ui.column([Tham số nghiệp vụ], [Thẻ], [Quản lý cơ sở xem và điều chỉnh tham
      số.]),

    ui.column([Tài khoản, phân quyền], [Thẻ], [Quản lý cơ sở tạo, sửa vai trò,
      khóa hoặc mở khóa và đặt lại mật khẩu tài khoản.]),
  ),
  caption: [Đặc tả giao diện cài đặt],
)
