#import "../../lib/ui.typ" as ui

=== Thiết kế giao diện tạo đơn đặt tiệc

Tuyến `/booking` chia giao diện thành các bước thông tin tiệc, người đặt, chọn
món, dịch vụ và xem lại. Một đơn gồm ít nhất một bữa, mỗi bữa có thông tin riêng
@br-multi-meal.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]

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

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]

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
        Thanh toán để tạo mã; mã còn hạn có nút Đổi số tiền, mã hết hạn có nút
        Tạo mã QR mới. Nếu thiếu cấu hình tài khoản ngân hàng, hiện thông báo
        lỗi. Nút Thử nghiệm: báo đã nhận tiền giả lập thông báo từ dịch vụ thanh
        toán, không phải xác nhận thanh toán thực.],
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
