#import "../../lib/ui.typ" as ui

#show par: it => block(sticky: true, it)

=== Thiết kế giao diện tạo đơn đặt tiệc

Tuyến `/booking` chia giao diện thành các bước thông tin tiệc, người đặt, chọn
món, dịch vụ và xem lại. Một đơn gồm ít nhất một bữa, mỗi bữa có thông tin riêng
@br-multi-meal.

#ui.ui-figure(
  "/assets/images/interface/booking.jpg",
  [Giao diện tạo đơn đặt tiệc],
)

#figure(
  ui.ui-table(
    ui.column(
      [Bước và danh sách bữa],
      [Điều hướng],
      [Chọn bước đã đủ điều kiện và chuyển giữa các bữa; tại bước thông tin tiệc
        hoặc chọn món, nếu dữ liệu không hợp lệ thì đưa người dùng về bữa đầu
        tiên có lỗi.],
    ),
    ui.column(
      [Thông tin bữa],
      [Nhóm trường],
      [Thêm hoặc chuyển giữa các bữa, nhập thời gian, địa điểm và số bàn; chọn
        món hoặc set và dịch vụ ở các bước tương ứng. Điều kiện thời gian và số
        bàn theo @br-tables; giá tạm tính và cảnh báo số món theo @br-pricing.],
    ),
    ui.column(
      [Người đặt],
      [Nhóm trường],
      [Nhập thông tin liên hệ; với khách đã đăng nhập, tên và số điện thoại lấy
        từ phiên đăng nhập.],
    ),
    ui.column(
      [Xem lại và tổng tạm tính],
      [Khối thông tin],
      [Xem các bữa, thông tin liên hệ và tiền tạm tính; có thể quay lại sửa
        trước khi gửi.],
    ),
    ui.column(
      [Gửi đơn],
      [Nút],
      [Gửi đơn khi dữ liệu hợp lệ; nếu chưa đăng nhập, chuyển đến đăng nhập và
        giữ lựa chọn để quay lại bước xem lại. Sau khi gửi, trạng thái Đã gửi
        đơn dẫn về trang chủ hoặc xem đơn của tôi.],
    ),
  ),
  caption: [Đặc tả giao diện tạo đơn đặt tiệc],
)

=== Thiết kế giao diện xem và xác nhận hợp đồng

Tuyến `/account/contracts/[number]` hiển thị thông tin và thao tác tương ứng với
trạng thái thực tế. Theo @br-deposit, hợp đồng có hiệu lực khi khách xác nhận và
cọc đủ trong thời hạn; hai việc có thể thực hiện theo thứ tự bất kỳ.

#ui.ui-figure(
  "/assets/images/interface/customer-contract.jpg",
  [Giao diện xem và xác nhận hợp đồng],
)

#figure(
  ui.ui-table(
    ui.column(
      [Nội dung hợp đồng],
      [Khối thông tin],
      [Hiển thị từng bữa, tổng giá trị, khoản đã trả, điều khoản và trạng thái;
        có liên kết mở tài liệu hợp đồng. Khi chờ xác nhận và cọc, hiển thị thời
        gian còn lại.],
    ),
    ui.column(
      [Xác nhận hợp đồng],
      [Nút],
      [Khi hợp đồng đang chờ và khách chưa đồng ý, mở hộp thoại xác nhận; nếu đã
        đồng ý nhưng hợp đồng vẫn đang chờ thì hiển thị thời điểm xác nhận.],
    ),
    ui.column(
      [Trạng thái thanh toán],
      [Khối thông tin],
      [Khi đang chờ, cho biết đã đủ cọc hay chưa; nếu chưa đủ, mở thẻ đặt cọc.
        Mức cọc theo @ts-deposit và @ts-deposit-max; tiền được phân bổ theo giá
        trị từng bữa @br-allocation.],
    ),
  ),
  caption: [Đặc tả tổng quan và xác nhận hợp đồng],
)

#figure(
  ui.ui-table(
    ui.column(
      [Đặt cọc],
      [Thẻ],
      [Hiện khi hợp đồng đang chờ. Nếu chưa đủ cọc, chọn cọc tối thiểu; khi còn
        khoản ngoài cọc, có thể trả nhiều hơn trong giới hạn hoặc trả toàn bộ.
        Xem phân bổ theo giá trị bữa; khi đủ cọc, thẻ báo đã đủ.],
    ),
    ui.column(
      [Thanh toán và mã QR],
      [Thẻ và nút],
      [Thẻ thanh toán hiện khi có quyết toán chưa đóng của bữa chờ quyết toán
        hoặc có số dư âm; số dư âm hiện thông báo hoàn tiền, số dư bằng không
        báo đã thanh toán đủ. Với khoản cần trả, chọn số tiền hợp lệ và bấm
        Thanh toán để mở cổng SePay Sandbox. Khi yêu cầu còn hạn, thẻ hiện số
        tiền, mã thanh toán, thời gian còn lại, nút Thanh toán và Đổi số tiền.
        Sau khi rời cổng, trang kết quả thanh toán tự đọc lại trạng thái từ máy
        chủ và báo đã nhận thanh toán khi giao dịch thành công.],
    ),
    ui.column(
      [Thay đổi],
      [Thẻ],
      [Hiện khi có phụ lục chờ xác nhận hoặc chờ cọc bổ sung. Xem trước và sau,
        chênh lệch và cọc thêm; bấm Đồng ý thay đổi khi phụ lục chờ xác nhận.
        Khi chờ cọc bổ sung, thanh toán bằng cùng quy trình mã QR.],
    ),
    ui.column(
      [Hủy bữa],
      [Thẻ],
      [Hiện khi hợp đồng đang chờ hoặc có hiệu lực và có bữa dự kiến, đã xác
        nhận hoặc đang chuẩn bị. Chọn từng bữa hoặc tất cả, nhập lý do, xem số
        hoàn và không hoàn, rồi xác nhận hủy trong hộp thoại; chưa chọn bữa thì
        nút hủy bị khóa.],
    ),
    ui.column(
      [Đánh giá],
      [Thẻ],
      [Hiện khi có bữa hoàn tất. Với bữa chưa đánh giá, chọn số sao, nhập nhận
        xét và bấm Gửi đánh giá; chưa chọn sao thì không gửi được. Bữa đã đánh
        giá hiển thị điểm và nhận xét đã ghi.],
    ),
  ),
  caption: [Đặc tả các thao tác theo thẻ của hợp đồng khách],
)

Luồng thanh toán trực tuyến được minh họa bằng khoản cọc bổ sung của một phụ lục
tăng bàn. Khách đồng ý thay đổi, chọn số tiền và bấm Thanh toán để sang cổng
SePay Sandbox; giao dịch ở cổng này là mô phỏng, không chuyển tiền thật.

#ui.ui-figure(
  "/assets/images/interface/payment-choose.jpg",
  [Giao diện chọn số tiền cọc bổ sung],
  height: 8.3cm,
)

Trên cổng, khách chọn chuyển khoản qua VietQR. Trang hiển thị mã QR, số tiền,
tài khoản ngân hàng giả lập và nội dung chuyển khoản; nút Giả lập thanh toán
thay cho việc quét mã bằng ứng dụng ngân hàng.

#ui.ui-figure(
  "/assets/images/interface/payment-qr.jpg",
  [Giao diện mã VietQR tại cổng SePay Sandbox],
  height: 8.3cm,
)

Sau khi cổng báo thành công, khách được đưa về tuyến `/payment-return`. Trang
này đọc trạng thái từ máy chủ và chỉ báo đã nhận thanh toán khi giao dịch đã
được ghi.

#ui.ui-figure(
  "/assets/images/interface/payment-result.jpg",
  [Giao diện kết quả thanh toán],
  height: 8.3cm,
)

Khi đủ cọc bổ sung, phụ lục được áp dụng: hợp đồng cập nhật số bàn, tổng giá trị
và số tiền đã trả.

#ui.ui-figure(
  "/assets/images/interface/payment-contract-updated.jpg",
  [Giao diện hợp đồng sau khi thanh toán cọc bổ sung],
  height: 8.3cm,
)

Với bữa đã trả đủ, thẻ Thanh toán hiển thị số còn phải thu bằng không và thông
báo đã thanh toán đủ.

#ui.ui-figure(
  "/assets/images/interface/payment-paid-full.jpg",
  [Giao diện thanh toán khi bữa tiệc đã trả đủ],
  height: 8.3cm,
)
