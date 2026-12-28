#import "../../lib/ui.typ" as ui

#show par: it => block(sticky: true, it)

=== Thiết kế giao diện tổng quan nội bộ

`/admin` tập trung công việc và lịch tiệc cho nhân viên.

#ui.ui-figure(
  "/assets/images/interface/admin-dashboard.jpg",
  [Giao diện tổng quan nội bộ],
)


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

#ui.ui-figure(
  "/assets/images/interface/admin-orders.jpg",
  [Giao diện danh sách đơn đặt tiệc],
)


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

#ui.ui-figure(
  "/assets/images/interface/admin-order-detail.jpg",
  [Giao diện chi tiết đơn],
)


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

#ui.ui-figure(
  "/assets/images/interface/admin-contracts.jpg",
  [Giao diện danh sách hợp đồng],
)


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

#ui.ui-figure(
  "/assets/images/interface/admin-contract-detail.jpg",
  [Giao diện chi tiết hợp đồng nội bộ],
)


#figure(
  ui.ui-table(
    ui.column([Tổng quan, ký], [Thẻ], [Tư vấn và kế toán xem các bữa, điều kiện
      hiệu lực, giao dịch và các bữa đã hủy. Khi hợp đồng đang chờ và chưa xác
      nhận, nhập người ký, ảnh trang đã ký rồi lưu bản ký giấy. Với bữa hoàn
      tất, có thể ghi đánh giá hộ nếu chưa có đánh giá.]),

    ui.column([Thu tiền], [Thẻ], [Kế toán chọn khoản cọc còn thiếu, cọc bổ sung
      hoặc số dư cần thu; nhập số tiền, phương thức, thời điểm, mã và ảnh chứng
      từ, điều chỉnh phân bổ từng bữa rồi ghi nhận. Nút bị khóa nếu số tiền
      không dương hoặc tổng phân bổ không bằng số thu; không có khoản cần thu
      thì hiện thông báo.]),

    ui.column([Sửa hợp đồng (phụ lục)], [Thẻ], [Tư vấn chọn bữa đã xác nhận của
      hợp đồng có hiệu lực, sửa số bàn hoặc đổi món, xem trước và sau, chênh
      lệch và cọc thêm; lập phụ lục khi bản xem trước không có lỗi. Phụ lục chờ
      có thể hủy; khi chờ xác nhận có thể ghi nhận ký giấy, còn khi chờ cọc thêm
      thì chuyển sang thu tiền hoặc khách trả qua QR.]),

    ui.column([Hủy bữa], [Thẻ], [Tư vấn chọn từng bữa đủ điều kiện hoặc tất cả,
      chọn khách yêu cầu hủy hay vắng mặt, nhập thời điểm yêu cầu và lý do; xem
      tiền được hoàn, không hoàn rồi xác nhận hủy. Chưa có bản xem trước hợp lệ
      thì nút hủy bị khóa.]),

    ui.column([Quyết toán], [Thẻ], [Kế toán xem các khoản theo bữa; khi chưa
      đóng, số dư dương dẫn tới ghi thu, số dư âm mở ghi hoàn. Bữa chờ quyết
      toán có số dư bằng không có nút đóng; dụng cụ đã xuất mà chưa kiểm đếm
      được cảnh báo chưa quyết toán được. Bữa đã hủy tự đóng khi số dư về không.
      Quản lý cơ sở có quyền các thẻ trên.]),
  ),
  caption: [Đặc tả giao diện chi tiết hợp đồng nội bộ],
)


=== Thiết kế giao diện vận hành bữa

`/admin/meals/[id]` theo dõi và xử lý từng bữa.

#ui.ui-figure(
  "/assets/images/interface/admin-meal.jpg",
  [Giao diện vận hành bữa],
)


#figure(
  ui.ui-table(
    ui.column([Chọn bữa], [Điều hướng], [Chuyển sang bữa khác trong danh sách
      vận hành.]),

    ui.column([Tiến độ], [Thẻ], [Tư vấn và thủ kho xem điều kiện, chuyển bước
      theo trạng thái bữa; nút chuyển bị khóa nếu hợp đồng chưa có hiệu lực.]),

    ui.column([Phân công], [Thẻ], [Khi bữa đã xác nhận, nhân sự thêm, bỏ hoặc
      sửa dòng nhân viên, vị trí, nhiệm vụ và thời gian rồi lưu; chỉ bật lưu khi
      có thay đổi và báo lỗi trên người không khớp vị trí. Khi bữa đã bắt đầu
      chuẩn bị, phân công đã lưu chỉ hiển thị để xem.]),

    ui.column([Xuất dụng cụ], [Thẻ], [Cột Cần lấy theo số giữ của bữa và nút đặt
      lại theo số giữ; thủ kho nhập số thực xuất, khôi phục số đã nhập trên
      phiếu nháp nếu có. Chỉ xuất khi có ít nhất một dụng cụ và không dòng nào
      vượt số sẵn sàng. Phiếu mở khi bữa đã xác nhận hoặc đang chuẩn bị; phiếu
      đã xuất hoặc kiểm đếm được hiển thị để xem.]),

    ui.column([Kiểm đếm], [Thẻ], [Khi bữa chờ kiểm đếm hoặc đã hủy và có phiếu
      đã xuất, thủ kho nhập số tốt, hư, mất, phần khách chịu, người kiểm đếm,
      ghi chú và ảnh rồi xác nhận; giá chốt và tiền xem trước lấy theo hợp đồng,
      ghi chú trùng được gộp lại. Nút bị khóa nếu dòng không hợp lệ, thiếu giá
      chốt hoặc thiếu người kiểm đếm; biên bản đã xác nhận chỉ hiển thị kết quả.
      Quản lý cơ sở có quyền các thẻ.]),
  ),
  caption: [Đặc tả giao diện vận hành bữa],
)


=== Thiết kế giao diện nhân sự

`/admin/staff` quản lý hồ sơ nhân viên; nhân sự và quản lý cơ sở có quyền.

#ui.ui-figure(
  "/assets/images/interface/admin-staff.jpg",
  [Giao diện nhân sự],
)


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

#ui.ui-figure(
  "/assets/images/interface/admin-ingredients.jpg",
  [Giao diện nguyên liệu],
)


#figure(
  ui.ui-table(
    ui.column([Phiếu nhập], [Thẻ], [Thủ kho chọn tháng, xem hoặc xuất danh sách,
      tạo và sửa phiếu gồm nhà cung cấp, nguyên liệu, lượng và đơn giá. Nút tạo
      bị khóa khi chưa có nguyên liệu đang dùng; tháng đã chốt không ghi hoặc
      sửa phiếu được.]),

    ui.column([Kiểm kê], [Thẻ], [Thủ kho chọn tháng, nhập lượng thực tế và ghi
      chú, lưu tạm hoặc gửi kế toán chốt; gửi yêu cầu đủ các dòng hợp lệ. Kỳ đầu
      có thể nhập tồn đầu; kỳ đã chốt hoặc chưa có tồn đầu không sửa kiểm kê
      được.]),

    ui.column([Chốt kỳ], [Thẻ], [Kế toán xem giá trị tồn và chi phí tiêu thụ; kỳ
      chờ chốt có nút Chốt kỳ hoặc Trả về kiểm kê kèm lý do. Kỳ đã chốt có nút
      Mở lại kỳ kèm lý do; chỉ kỳ đã chốt gần nhất được mở lại, các kỳ sau trở
      về nháp. Sau khi chốt, quản lý cơ sở có thể xem gợi ý mục tiêu chi phí
      nguyên liệu.]),

    ui.column([Đề xuất giá], [Thẻ], [Quản lý cơ sở mở đợt tháng này, chọn đợt,
      xem đề xuất và các món bị ảnh hưởng, quyết định từng đề xuất; giá bán món
      không tự đổi.]),

    ui.column([Danh mục], [Thẻ], [Quản lý cơ sở thêm nguyên liệu, sửa tên, đơn
      vị, giá, ngừng dùng hoặc dùng lại; có thể xuất danh sách.]),
  ),
  caption: [Đặc tả giao diện nguyên liệu],
)


=== Thiết kế giao diện dụng cụ

`/admin/equipment` hỗ trợ thủ kho theo dõi và xử lý dụng cụ.

#ui.ui-figure(
  "/assets/images/interface/admin-equipment.jpg",
  [Giao diện dụng cụ],
)


#figure(
  ui.ui-table(
    ui.column([Tồn kho], [Thẻ], [Xem số lượng và mức tồn dụng cụ.]),

    ui.column([Nhập mua], [Thẻ], [Tạo phiếu nhập hoặc lập từ danh sách thiếu;
      nhập nhà cung cấp, dụng cụ, số lượng và đơn giá rồi lưu. Không có dụng cụ
      trong danh sách thì nút tạo phiếu bị khóa.]),

    ui.column([Đồ hư], [Thẻ], [Chọn dụng cụ hư, cách xử lý, số lượng và lý do
      rồi lưu; số lượng phải dương và không vượt lượng hư. Xem lịch sử xử lý.]),

    ui.column([Danh mục], [Thẻ], [Xem danh mục; quản lý cơ sở sửa và đổi trạng
      thái sử dụng.]),
  ),
  caption: [Đặc tả giao diện dụng cụ],
)


=== Thiết kế giao diện thực đơn và dịch vụ nội bộ

`/admin/catalog` dành cho quản lý cơ sở quản lý danh mục.

#ui.ui-figure(
  "/assets/images/interface/admin-catalog.jpg",
  [Giao diện thực đơn và dịch vụ nội bộ],
)


#figure(
  ui.ui-table(
    ui.column([Món, định lượng], [Thẻ], [Thêm, sửa món và định lượng; ngưng hoặc
      phục vụ lại, xóa theo lịch sử.]),

    ui.column([Set thực đơn], [Thẻ], [Thêm hoặc sửa set và các món trong set;
      ngưng, phục vụ lại hoặc xóa theo lịch sử.]),

    ui.column([Dịch vụ], [Thẻ], [Thêm, sửa, ngưng hoặc phục vụ lại dịch vụ; thao
      tác xóa bị hạn chế khi đã có lịch sử.]),
  ),
  caption: [Đặc tả giao diện thực đơn và dịch vụ nội bộ],
)


=== Thiết kế giao diện báo cáo

`/admin/reports` trình bày số liệu theo vai trò.

#ui.ui-figure(
  "/assets/images/interface/admin-reports.jpg",
  [Giao diện báo cáo],
)


#figure(
  ui.ui-table(
    ui.column([Doanh thu, food cost], [Thẻ], [Kế toán xem báo cáo doanh thu và
      chi phí.]),

    ui.column([Dụng cụ], [Thẻ], [Thủ kho xem báo cáo; ô chọn loại dưới ngưỡng
      chưa được kết nối với chức năng lọc nên bảng vẫn hiển thị tất cả dụng cụ.
      Quản lý cơ sở có quyền cả hai thẻ.]),
  ),
  caption: [Đặc tả giao diện báo cáo],
)


=== Thiết kế giao diện cài đặt

`/admin/settings` quản lý mật khẩu và thiết lập nội bộ.

#ui.ui-figure(
  "/assets/images/interface/admin-settings.jpg",
  [Giao diện cài đặt],
)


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
