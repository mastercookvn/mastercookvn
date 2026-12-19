#import "../lib/diagrams.typ": diagram

= Phân tích

MastercookVN hỗ trợ từ khi khách tìm hiểu dịch vụ, gửi đơn đặt tiệc đến khi
quyết toán hợp đồng và đánh giá sau bữa. Chương này liệt kê 38 ca sử dụng theo
sáu nhóm nghiệp vụ và đặc tả 16 ca chính, dựa trên tài liệu đặc tả của dự án
@mastercookvn-specification.

#figure(
  diagram(
    ```mermaid
    %%{init: {"flowchart": {"nodeSpacing": 18, "rankSpacing": 28}}}%%
    flowchart LR
      customer["Khách hàng"]
      staff["Nhân sự nội bộ"]
      subgraph system["MastercookVN"]
        accounts(["Tài khoản và danh mục"])
        booking(["Đặt tiệc"])
        contracts(["Hợp đồng và thanh toán"])
        operations(["Tổ chức phục vụ và phân công"])
        inventory(["Nguyên liệu và dụng cụ"])
        reports(["Đánh giá và báo cáo"])
      end
      customer --- accounts
      customer --- booking
      customer --- contracts
      customer --- reports
      staff --- system
      contracts --- payment["Cổng thanh toán"]
    ```.text,
    width: 88%,
    alt: "Khách hàng, nhân sự nội bộ và cổng thanh toán tương tác với sáu nhóm nghiệp vụ của MastercookVN.",
  ),
  kind: image,
  caption: [Sơ đồ ca sử dụng tổng quát],
) <chapter-two-overview>

@chapter-two-overview gom các chức năng thành sáu nhóm. Khách hàng tham gia nhóm
đánh giá và báo cáo qua chức năng đánh giá sau bữa. Cổng thanh toán chỉ tham gia
thanh toán trực tuyến. Đường nối từ nhân sự nội bộ đến ranh giới hệ thống đại
diện cho các vai trò tư vấn, kế toán, thủ kho và quản lý nhân sự tham gia theo
quyền trên cả sáu nhóm. Quản lý cơ sở kế thừa quyền của các vai trò nội bộ. Cột
tác nhân chính ở mỗi bảng cho biết ai trực tiếp thực hiện từng ca.

#include "accounts-and-catalog.typ"
#include "booking.typ"
#include "contracts-and-payments.typ"
#include "operations-and-staffing.typ"
#include "ingredients-and-equipment.typ"
#include "reviews-and-reports.typ"
