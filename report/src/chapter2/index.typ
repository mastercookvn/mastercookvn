#import "../lib/diagrams.typ": diagram

= Phân tích

MastercookVN hỗ trợ từ khi khách tìm hiểu dịch vụ, gửi đơn đặt tiệc đến khi
quyết toán hợp đồng và đánh giá sau bữa. Chương này liệt kê 38 use case theo sáu
nhóm nghiệp vụ và đặc tả 16 use case chính, dựa trên tài liệu đặc tả của dự án
@mastercookvn-specification.

#figure(
  diagram(
    ```mermaid
    flowchart LR
      customer["Khách hàng"]
      internalStaff["Nhân sự nội bộ (trừu tượng)"]
      consultant["Tư vấn"]
      accountant["Kế toán"]
      storekeeper["Thủ kho"]
      hrManager["Quản lý nhân sự"]
      branchManager["Quản lý cơ sở"]
      paymentService["Dịch vụ thanh toán"]
      consultant -->|kế thừa| internalStaff
      accountant -->|kế thừa| internalStaff
      storekeeper -->|kế thừa| internalStaff
      hrManager -->|kế thừa| internalStaff
      branchManager -->|kế thừa| consultant
      branchManager -->|kế thừa| accountant
      branchManager -->|kế thừa| storekeeper
      branchManager -->|kế thừa| hrManager
      subgraph application["MastercookVN"]
        access(["Tài khoản và danh mục"])
        booking(["Đặt tiệc"])
        contracts(["Hợp đồng và thanh toán"])
        staffing(["Tổ chức phục vụ và phân công"])
        inventory(["Nguyên liệu và dụng cụ"])
        reports(["Đánh giá và báo cáo"])
      end
      customer --- access
      customer --- booking
      customer --- contracts
      customer --- reports
      internalStaff --- access
      internalStaff --- reports
      consultant --- booking
      consultant --- contracts
      consultant --- staffing
      consultant --- reports
      accountant --- contracts
      accountant --- inventory
      accountant --- reports
      storekeeper --- access
      storekeeper --- staffing
      storekeeper --- inventory
      storekeeper --- reports
      hrManager --- staffing
      branchManager --- access
      branchManager --- inventory
      paymentService --- contracts
    ```.text,
    width: 100%,
    alt: "Các tác nhân và sáu nhóm nghiệp vụ chính của MastercookVN.",
  ),
  kind: image,
  caption: [
    Sơ đồ use case tổng quát#footnote[Do sơ đồ rộng nên khó đọc khi in; xem bản
      trực tuyến tại
      #link("https://mastercookvn.github.io/mastercookvn/business/use-case-overview.html")[Use Case Overview | Mastercookvn]
      để đọc rõ hơn.]
  ],
) <chapter-two-overview>

@chapter-two-overview thể hiện các nhóm nghiệp vụ chính và tác nhân tham gia.
Quản lý cơ sở kế thừa quyền của các vai trò nội bộ. Các bảng bên dưới liệt kê
từng use case và tác nhân chính tương ứng.

#include "accounts-and-catalog.typ"
#include "booking.typ"
#include "contracts-and-payments.typ"
#include "operations-and-staffing.typ"
#include "ingredients-and-equipment.typ"
#include "reviews-and-reports.typ"
