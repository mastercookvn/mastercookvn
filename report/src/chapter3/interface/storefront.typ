#import "../../lib/ui.typ" as ui

#show par: it => block(sticky: true, it)

=== Thiết kế giao diện trang chủ

`/` giới thiệu dịch vụ và dẫn khách đến các nội dung đặt tiệc.

#ui.ui-figure(
  "/assets/images/interface/home.jpg",
  [Giao diện trang chủ],
)


#figure(
  ui.ui-table(
    ui.column([Giới thiệu], [Khối thông tin], [Giới thiệu dịch vụ, hành trình
      phục vụ và hướng dẫn đặt tiệc.]),

    ui.column([Món và set nổi bật], [Danh sách], [Xem các món, set nổi bật và
      chuyển tới thực đơn.]),

    ui.column([Đặt tiệc], [Liên kết], [Mở quy trình đặt tiệc; giới thiệu các
      loại tiệc và lời mời liên hệ.]),
  ),
  caption: [Đặc tả giao diện trang chủ],
)


=== Thiết kế giao diện thực đơn

`/menu` cho khách tìm và xem món ăn hoặc set thực đơn.

#ui.ui-figure(
  "/assets/images/interface/menu.jpg",
  [Giao diện thực đơn],
)


#figure(
  ui.ui-table(
    ui.column([Món ăn], [Thẻ], [Tìm món, lọc theo loại món và xem giá mỗi
      bàn.]),

    ui.column([Set thực đơn], [Thẻ], [Tìm set, xem giá và mở chi tiết các món
      trong set.]),
  ),
  caption: [Đặc tả giao diện thực đơn],
)


=== Thiết kế giao diện dịch vụ và chính sách

`/services` giới thiệu dịch vụ đi kèm và chính sách.

#ui.ui-figure(
  "/assets/images/interface/services.jpg",
  [Giao diện dịch vụ và chính sách],
)


#figure(
  ui.ui-table(
    ui.column([Dịch vụ], [Danh sách], [Xem các dịch vụ và giá; tìm kiếm theo nội
      dung.]),

    ui.column([Chính sách], [Khối thông tin], [Xem chính sách phục vụ và hoàn
      tiền khi hủy tiệc.]),
  ),
  caption: [Đặc tả giao diện dịch vụ và chính sách],
)


=== Thiết kế giao diện đăng nhập và tạo tài khoản

`/login` tiếp nhận thông tin xác thực của khách và nhân viên.

#ui.ui-figure(
  "/assets/images/interface/login.jpg",
  [Giao diện đăng nhập và tạo tài khoản],
)


#figure(
  ui.ui-table(
    ui.column([Đăng nhập], [Biểu mẫu], [Nhập số điện thoại và mật khẩu để đăng
      nhập.]),

    ui.column([Tạo tài khoản], [Thẻ], [Nhập thông tin khách và mật khẩu để đăng
      ký.]),

    ui.column([Quên mật khẩu], [Liên kết], [Mở hướng dẫn đặt lại mật khẩu.]),
  ),
  caption: [Đặc tả giao diện đăng nhập và tạo tài khoản],
)


=== Thiết kế giao diện tra cứu đơn

`/lookup` cho khách tra cứu tình trạng đơn theo thông tin liên hệ.

#ui.ui-figure(
  "/assets/images/interface/lookup.jpg",
  [Giao diện tra cứu đơn],
)


#figure(
  ui.ui-table(
    ui.column([Tra cứu], [Biểu mẫu], [Nhập số điện thoại và mã đơn để tìm tình
      trạng đơn.]),

    ui.column([Xem đơn của tôi], [Liên kết], [Mở trang tài khoản để xem các đơn
      gắn với số điện thoại.]),
  ),
  caption: [Đặc tả giao diện tra cứu đơn],
)


=== Thiết kế giao diện tài khoản khách

`/account` dành cho khách đã đăng nhập; phiên khác được chuyển đến đăng nhập.

#ui.ui-figure(
  "/assets/images/interface/account.jpg",
  [Giao diện tài khoản khách],
)


#figure(
  ui.ui-table(
    ui.column([Đơn của tôi], [Thẻ], [Lọc tất cả, đang xử lý hoặc đã hoàn tất;
      xem đơn, rút đơn chờ và mở hợp đồng hoặc thanh toán khi có.]),

    ui.column([Thông tin tài khoản], [Thẻ], [Xem thông tin liên hệ và đổi mật
      khẩu; sau đổi mật khẩu cần đăng nhập lại.]),

    ui.column([Đặt tiệc mới], [Liên kết], [Mở biểu mẫu đặt tiệc.]),
  ),
  caption: [Đặc tả giao diện tài khoản khách],
)


=== Thiết kế giao diện tài liệu hợp đồng

`/contracts/[number]/document` hiển thị bản tài liệu hợp đồng độc lập.

#ui.ui-figure(
  "/assets/images/interface/contract-document.jpg",
  [Giao diện tài liệu hợp đồng],
)


#figure(
  ui.ui-table(
    ui.column([Nội dung hợp đồng], [Tài liệu], [Xem thông tin hai bên, các bữa,
      giá, điều khoản và phần ký.]),

    ui.column([In hoặc lưu PDF], [Nút], [Mở chức năng in của trình duyệt.]),

    ui.column([Không tìm thấy], [Thông báo], [Hiện khi không tìm thấy hợp đồng
      sau khi tải dữ liệu.]),
  ),
  caption: [Đặc tả giao diện tài liệu hợp đồng],
)
