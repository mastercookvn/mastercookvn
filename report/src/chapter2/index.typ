#import "../lib/diagrams.typ": diagram

= Phân tích

MastercookVN hỗ trợ từ khi khách tìm hiểu dịch vụ, gửi đơn đặt tiệc đến khi
quyết toán hợp đồng và đánh giá sau bữa. Báo cáo tập trung trình bày các use
case tiêu biểu; danh mục và đặc tả đầy đủ được công bố trong tài liệu trực tuyến
của dự án @mastercookvn-specification.

#figure(
  diagram(
    read("usecase-overview.mmd"),
    site-config: (look: "classic", layout: "shoal"),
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
một số use case tiêu biểu. Việc điều chỉnh bữa bao gồm kiểm tra khả năng phục vụ
khi tăng số bàn; xem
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
