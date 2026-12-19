#import "../lib/diagrams.typ": diagram

= Phân tích

MastercookVN hỗ trợ từ khi khách tìm hiểu dịch vụ, gửi đơn đặt tiệc đến khi
quyết toán hợp đồng và đánh giá sau bữa. Báo cáo tập trung trình bày các use
case tiêu biểu; danh mục và đặc tả đầy đủ được công bố trong tài liệu trực tuyến
của dự án @mastercookvn-specification.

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
      subgraph accounts["Tài khoản"]
        ucTk01(["UC-TK-01: Đăng ký tài khoản khách"])
        ucTk02(["UC-TK-02: Đăng nhập, đăng xuất, đổi mật khẩu"])
        ucTk03(["UC-TK-03: Quản lý tài khoản nội bộ và phân quyền"])
      end
      subgraph catalog["Danh mục"]
        ucDm01(["UC-DM-01: Quản lý loại món và món ăn"])
        ucDm02(["UC-DM-02: Quản lý bộ thực đơn"])
        ucDm03(["UC-DM-03: Quản lý nguyên liệu và định lượng món"])
        ucDm04(["UC-DM-04: Quản lý dịch vụ"])
        ucDm05(["UC-DM-05: Quản lý danh mục dụng cụ"])
        ucDm07(["UC-DM-07: Quản lý tham số nghiệp vụ"])
      end
      subgraph booking["Đặt tiệc"]
        ucDt01(["UC-DT-01: Xem danh mục và tạm tính"])
        ucDt02(["UC-DT-02: Tạo đơn đặt tiệc"])
        ucDt03(["UC-DT-03: Khảo sát địa điểm"])
        ucDt04(["UC-DT-04: Kiểm tra khả năng phục vụ"])
        ucDt05(["UC-DT-05: Xác nhận nhận hoặc từ chối đơn"])
        ucDt06(["UC-DT-06: Tra cứu đơn, hợp đồng và lịch sử thanh toán"])
      end
      subgraph contracts["Hợp đồng và thanh toán"]
        ucHd01(["UC-HD-01: Lập và phát hành hợp đồng"])
        ucHd02(["UC-HD-02: Xác nhận hợp đồng"])
        ucHd03(["UC-HD-03: Thanh toán trực tuyến"])
        ucHd04(["UC-HD-04: Ghi nhận thanh toán thủ công"])
        ucHd05(["UC-HD-05: Điều chỉnh bữa bằng phụ lục"])
        ucHd06(["UC-HD-06: Hủy bữa hoặc hợp đồng"])
        ucHd07(["UC-HD-07: Ghi nhận hoàn tiền"])
        ucHd08(["UC-HD-08: Quyết toán bữa và hoàn tất hợp đồng"])
      end
      subgraph staffing["Tổ chức phục vụ và phân công"]
        ucNs01(["UC-NS-01: Quản lý hồ sơ nhân sự"])
        ucNs02(["UC-NS-02: Phân công nhân sự theo bữa"])
        ucVh01(["UC-VH-01: Cập nhật tiến độ bữa"])
      end
      subgraph inventory["Nguyên liệu và dụng cụ"]
        ucKho01(["UC-KHO-01: Ghi nhận nhập nguyên liệu"])
        ucKho02(["UC-KHO-02: Kiểm kê nguyên liệu cuối tháng"])
        ucKho03(["UC-KHO-03: Chốt kỳ và tính tỷ lệ chi phí nguyên liệu theo tháng"])
        ucKho04(["UC-KHO-04: Xử lý đề xuất giá nguyên liệu tháng"])
        ucKho05(["UC-KHO-05: Nhập mua dụng cụ"])
        ucKho06(["UC-KHO-06: Xuất dụng cụ cho bữa"])
        ucKho07(["UC-KHO-07: Thu hồi, kiểm đếm và bồi thường"])
        ucKho08(["UC-KHO-08: Phục hồi hoặc loại bỏ dụng cụ hư"])
      end
      subgraph reports["Đánh giá và báo cáo"]
        ucCs01(["UC-CS-01: Ghi nhận đánh giá sau bữa"])
        ucBc01(["UC-BC-01: Xem bảng tổng quan và cảnh báo"])
        ucBc02(["UC-BC-02: Xem báo cáo doanh thu và chi phí nguyên liệu"])
        ucBc03(["UC-BC-03: Xem báo cáo dụng cụ"])
      end
      customer --- ucTk01
      customer --- ucTk02
      customer --- ucDt01
      customer --- ucDt02
      customer --- ucDt06
      customer --- ucHd02
      customer --- ucHd03
      customer --- ucHd05
      customer --- ucHd06
      customer --- ucCs01
      internalStaff --- ucTk02
      internalStaff --- ucBc01
      consultant --- ucDt02
      consultant --- ucDt03
      consultant --- ucDt04
      consultant --- ucDt05
      consultant --- ucDt06
      consultant --- ucHd01
      consultant --- ucHd02
      consultant --- ucHd05
      consultant --- ucHd06
      consultant --- ucVh01
      consultant --- ucCs01
      accountant --- ucDt06
      accountant --- ucHd04
      accountant --- ucHd07
      accountant --- ucHd08
      accountant --- ucKho03
      accountant --- ucBc02
      storekeeper --- ucDm05
      storekeeper --- ucVh01
      storekeeper --- ucKho01
      storekeeper --- ucKho02
      storekeeper --- ucKho05
      storekeeper --- ucKho06
      storekeeper --- ucKho07
      storekeeper --- ucKho08
      storekeeper --- ucBc03
      hrManager --- ucNs01
      hrManager --- ucNs02
      branchManager --- ucTk03
      branchManager --- ucDm01
      branchManager --- ucDm02
      branchManager --- ucDm03
      branchManager --- ucDm04
      branchManager --- ucDm05
      branchManager --- ucDm07
      branchManager --- ucKho04
      branchManager --- ucBc02
      branchManager --- ucBc03
      paymentService --- ucHd03
      ucDt05 -.->|bao gồm| ucDt04
      ucHd05 -.->|bao gồm khi tăng bàn| ucDt04
      ucHd07 -.->|mở rộng| ucHd06
      ucHd07 -.->|mở rộng| ucHd08
    ```.text,
    width: 100%,
    alt: "Các tác nhân, use case và quan hệ giữa các use case của MastercookVN.",
  ),
  kind: image,
  caption: [
    Sơ đồ use case tổng quát#footnote[Do sơ đồ rộng nên khó đọc khi in; xem bản
      trực tuyến tại
      #link(
        "https://mastercookvn.github.io/mastercookvn/business/use-case-overview.html",
      )[Use Case Overview | Mastercookvn]
      để đọc rõ hơn.]
  ],
) <chapter-two-overview>

@chapter-two-overview thể hiện các use case, tác nhân và quan hệ giữa các use
case. Quản lý cơ sở kế thừa quyền của các vai trò nội bộ. Báo cáo chỉ phân tích
một số use case tiêu biểu; xem
#link(
  "https://mastercookvn.github.io/mastercookvn/business/use-case-overview.html",
)[
  tài liệu trực tuyến]
để tra cứu đầy đủ danh mục và nội dung use case.

#include "accounts-and-catalog.typ"
#include "booking.typ"
#include "contracts-and-payments.typ"
#include "operations-and-staffing.typ"
#include "ingredients-and-equipment.typ"
#include "reviews-and-reports.typ"
