#import "../lib/usecase.typ": usecase, usecase-figure

= Phân tích

*Sơ đồ ca sử dụng tổng quát:* … Bổ sung sơ đồ theo các nhóm nghiệp vụ lớn: đặt
tiệc; hợp đồng và thanh toán; tổ chức phục vụ và phân công; quản lý nguyên liệu,
dụng cụ; đánh giá và báo cáo.

== Mô tả nghiệp vụ đặt tiệc

Khách gửi yêu cầu cho một hoặc nhiều bữa. Nhân viên tư vấn khảo sát từng bữa
trước khi quyết định nhận đơn. Đơn mới gửi chưa giữ dụng cụ hoặc nhân sự.

*Sơ đồ ca sử dụng chi tiết:* … Thể hiện các ca tạo đơn, khảo sát địa điểm, kiểm
tra nguồn lực và nhận hoặc từ chối đơn.

#usecase-figure(
  usecase(
    id: "UC-DT-02",
    name: [Tạo đơn đặt tiệc],
    actors: [Khách hàng, nhân viên tư vấn],
    pre-conditions: [Tác nhân đã đăng nhập; đơn có ít nhất một bữa.],
    post-conditions: [Lưu đơn chờ xử lý và các bữa dự kiến; chưa giữ nguồn
      lực.],
    basic-flow: [
      + Nhập thời gian, địa điểm, số bàn ăn, số bàn bố trí, thực đơn và dịch vụ
        của từng bữa.
      + Hệ thống kiểm tra dữ liệu và tính tiền tạm tính.
      + Khách xem lại thông tin và gửi đơn.
    ],
    alternate-flow: [Tư vấn đặt hộ: tìm hồ sơ khách theo số điện thoại hoặc tạo
      hồ sơ nếu chưa có.],
    exception-flow: [Nếu một bữa có dữ liệu không hợp lệ, chỉ rõ bữa cần sửa và
      không gửi đơn.],
    business-rules: [@br-multi-meal, @br-accounts, @br-tables, @br-pricing;
      @ts-booking-min, @ts-booking-max, @ts-tables-min. Số bàn bố trí không vượt
      số bàn ăn.],
  ),
  caption: [Đặc tả ca sử dụng tạo đơn đặt tiệc],
) <uc-dt-02>

#block(sticky: true)[*Sơ đồ hoạt động tạo đơn đặt tiệc:* …]

*Đặc tả:* Sau khi nhập các bữa, hệ thống kiểm tra từng bữa. Dữ liệu sai thì quay
lại bữa cần sửa. Nếu hợp lệ, hệ thống hiển thị bản tạm tính; khi khách xác nhận
gửi, hệ thống ghi nhận đơn chờ tư vấn xử lý.

== Mô tả nghiệp vụ hợp đồng và thanh toán

Khi tư vấn nhận đơn và giữ chỗ tạm thành công, hệ thống phát hành một hợp đồng
cho toàn bộ các bữa. Xác nhận của khách và thu cọc được ghi riêng. Chỉ khi cả
hai điều kiện đều đạt trong thời hạn giữ chỗ thì hợp đồng mới có hiệu lực
@mastercookvn-specification.

*Sơ đồ ca sử dụng chi tiết:* … Thể hiện các ca lập hợp đồng, xác nhận hợp đồng
và ghi nhận tiền cọc qua các phương thức thanh toán.

#include "issue-contract.typ"

#block(sticky: true)[*Sơ đồ tuần tự xác nhận hợp đồng và ghi nhận cọc:* …]

*Đặc tả:* Khách xác nhận trên hệ thống hoặc nhân viên tư vấn ghi nhận bản ký
giấy. Dịch vụ thanh toán thông báo kết quả thanh toán trực tuyến; kế toán ghi
nhận khoản tiền đã thu ngoài luồng. Sau mỗi lần ghi nhận, hệ thống đối chiếu xác
nhận và mức cọc: đủ cả hai thì chuyển sang giữ chỗ chính thức; hết hạn mà chưa
đủ thì giải phóng nguồn lực.
