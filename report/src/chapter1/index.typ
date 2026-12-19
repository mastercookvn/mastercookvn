= Tổng quan đề tài

== Hiện trạng

=== Đặc điểm nghiệp vụ

Dịch vụ nấu tiệc lưu động phục vụ tại địa điểm do khách hàng chuẩn bị. Mỗi bữa
tiệc có thể khác nhau về thời gian, địa điểm, thực đơn và quy mô. Một khách hàng
cũng có thể đặt nhiều bữa trong cùng một đơn. Đơn vị phục vụ cần phối hợp từ
tiếp nhận yêu cầu, khảo sát địa điểm, chuẩn bị món ăn và dụng cụ đến phân công
nhân sự, thu hồi dụng cụ và quyết toán sau tiệc.

Khi thông tin được trao đổi qua nhiều kênh và ghi chép rời rạc, việc đối chiếu
thực đơn, lịch làm việc, dụng cụ và các khoản thanh toán có thể mất nhiều thời
gian, dễ phát sinh sai sót. Các bữa trùng thời gian cần được xem xét theo nguồn
lực thực tế, thay vì chỉ dựa vào số lượng đơn trong ngày. Đây là những vấn đề
nhóm đặt ra khi phân tích bài toán, không phải kết luận từ một cuộc khảo sát
thống kê về toàn bộ thị trường.

=== Khảo sát các giải pháp liên quan

PITO giới thiệu nền tảng đặt tiệc cho phép khách xem thực đơn, gửi yêu cầu, nhận
báo giá và thanh toán; đơn vị này phối hợp với các đối tác để thực hiện dịch vụ
@pito-process. Trong khi đó, nhà hàng Sepia giới thiệu không gian tổ chức tiệc,
thực đơn và thông tin liên hệ trên website @sepia-home @sepia-menu. Hai website
phục vụ nhu cầu tìm hiểu và đặt tiệc theo mô hình khác với phạm vi một cơ sở nấu
tiệc lưu động của đề tài.

#figure(
  table(
    columns: (auto, 1fr, 1fr, 1fr),
    align: left,
    table.header([*Tiêu chí*], [*PITO*], [*Sepia*], [*Đề tài*]),
    [Đối tượng],
    [Nền tảng đặt tiệc phối hợp với đối tác],
    [Nhà hàng có không gian tổ chức tiệc],
    [Một cơ sở nấu tiệc lưu động],

    [Đặt tiệc],
    [Xem thực đơn, gửi yêu cầu trực tuyến],
    [Liên hệ nhà hàng để trao đổi về tiệc],
    [Khách tự đặt hoặc nhân viên đặt hộ],

    [Hợp đồng và thanh toán],
    [Báo giá, thanh toán trực tuyến],
    [Chưa xác minh qua thông tin công khai],
    [Hợp đồng nhiều bữa; theo dõi cọc, thu và hoàn],

    [Vận hành],
    [Phối hợp đối tác phục vụ],
    [Giới thiệu không gian và thực đơn],
    [Kiểm tra nguồn lực; phân công, xuất và thu hồi dụng cụ theo bữa],
  ),
  caption: [So sánh định hướng của một số giải pháp liên quan],
)

Bảng so sánh dựa trên thông tin do các đơn vị công bố và đặc tả của đề tài
@mastercookvn-specification; cột đề tài trình bày phạm vi dự kiến, không khẳng
định các chức năng đã được triển khai. Các chức năng không được nêu trong bảng
không có nghĩa là giải pháp tương ứng không hỗ trợ. Việc đánh giá chi tiết các
chức năng nội bộ của sản phẩm thương mại cần khảo sát trực tiếp.

== Giới thiệu đề tài

=== Mô tả chi tiết đề tài, các giới hạn

==== Lý do chọn đề tài

Đặt tiệc lưu động không chỉ là lựa chọn món ăn mà còn liên quan đến khả năng
phục vụ tại một địa điểm và thời gian cụ thể. Nếu các bộ phận sử dụng thông tin
không thống nhất, cơ sở có thể khó theo dõi cam kết với khách, kiểm tra nguồn
lực hoặc đối chiếu số tiền đã thu và chi phí phát sinh khi thu hồi dụng cụ.

Nhóm lựa chọn đề tài *“Xây dựng website quản lý dịch vụ nấu tiệc lưu động”* nhằm
nghiên cứu một quy trình thống nhất từ đặt tiệc đến quyết toán. Website hướng
đến hỗ trợ khách hàng đặt tiệc và giúp các bộ phận nội bộ quản lý thông tin
chung, đồng thời tôn trọng các bước cần con người khảo sát và xác nhận. Thông
qua đề tài, nhóm có cơ hội vận dụng kiến thức phân tích nghiệp vụ, thiết kế và
xây dựng phần mềm, cũng như rèn luyện kỹ năng phối hợp và quản lý công việc.

==== Phạm vi đề tài

===== Phạm vi tổ chức

Đề tài hướng đến một cơ sở nấu tiệc lưu động được quản lý tập trung, có nhân sự
và dụng cụ phục vụ các bữa tiệc tại địa điểm do khách hàng chuẩn bị. Hệ thống
không tổ chức quản lý chuỗi hoặc điều chuyển giữa các chi nhánh. So với cá nhân
chỉ nhận ít tiệc, cơ sở này có nhu cầu phối hợp nhiều vai trò và theo dõi nguồn
lực; so với nhà hàng, khách sạn hay doanh nghiệp nhiều chi nhánh, phạm vi không
bao gồm quản lý sảnh, phục vụ tại quán hoặc quản lý liên chi nhánh.

Số lượng nhân sự, đơn hàng và quy mô bàn tiệc trong tài liệu cũ không được xem
là giới hạn hoặc số liệu khảo sát đã xác nhận của hệ thống. Khả năng nhận tiệc
được kiểm tra theo nhân sự và dụng cụ trong các khoảng thời gian liên quan.

===== Phạm vi chức năng

Theo đặc tả, hệ thống dự kiến hỗ trợ các nhóm nghiệp vụ sau
@mastercookvn-specification:

- Quản lý tài khoản, khách hàng, món ăn, thực đơn, dịch vụ, nguyên liệu, dụng cụ
  và tham số nghiệp vụ.
- Cho phép khách xem danh mục, tạm tính và đặt tiệc; nhân viên tư vấn cũng có
  thể đặt hộ, ghi nhận khảo sát, kiểm tra nguồn lực và xác nhận nhận hoặc từ
  chối.
- Lập một hợp đồng cho một hoặc nhiều bữa; xác nhận trực tuyến hoặc ghi nhận ký
  giấy; theo dõi đặt cọc, điều chỉnh, hủy, thu và hoàn tiền.
- Quản lý hồ sơ và phân công nhân sự theo từng bữa; theo dõi nhập, xuất, thu hồi
  và kiểm đếm dụng cụ, bao gồm bồi thường khi có hư hỏng hoặc mất.
- Ghi nhận nhập nguyên liệu, kiểm kê và chốt chi phí theo tháng; đề xuất giá
  nguyên liệu và giá món để người quản lý xem xét.
- Quyết toán từng bữa, ghi nhận đánh giá sau bữa và xem các báo cáo nghiệp vụ.

Tạm tính không phải giá cam kết; giá được chốt khi phát hành hợp đồng. Nguyên
liệu không được trừ tồn theo từng bữa. Đánh giá được sử dụng nội bộ, không hiển
thị công khai. Tiền thu và hoàn được ghi nhận riêng; hệ thống không quản lý công
nợ trả chậm.

===== Giới hạn

Đề tài không cung cấp mặt bằng, không quản lý phục vụ tại quán, đối tác thuê
ngoài hay dịch vụ cho thuê dụng cụ độc lập. Trao đổi qua điện thoại hoặc Zalo
thực hiện ngoài hệ thống; không tự động gửi tin nhắn hoặc nhắc lịch. Hệ thống
không quản lý xe và chuyến vận chuyển, chấm công, nghỉ phép, đánh giá nhân viên
hay tính lương.

Không hỗ trợ dời ngày hoặc hoãn tiệc, phát sinh món, bàn ăn hay dịch vụ trong
lúc phục vụ, hóa đơn điện tử và theo dõi nguyên liệu theo lô hoặc hạn dùng. Việc
thanh toán trực tuyến dự kiến qua dịch vụ thanh toán; nhà cung cấp chưa được lựa
chọn @mastercookvn-specification.

==== Xác định đối tượng

===== Đối tượng người và hệ thống liên quan

Một tài khoản nội bộ có thể đảm nhiệm nhiều vai trò; hồ sơ nhân sự độc lập với
tài khoản. Các quyền được mô tả theo phạm vi nghiệp vụ của đặc tả.

#figure(
  table(
    columns: (auto, 1fr, auto),
    align: left,
    table.header([*Đối tượng*], [*Vai trò*], [*Truy cập hệ thống*]),
    [Khách hàng],
    [Xem danh mục, đặt tiệc, xác nhận, thanh toán, yêu cầu sửa hoặc hủy và đánh
      giá bữa của mình.],
    [Có],

    [Quản lý cơ sở],
    [Quản lý tài khoản, quyền, danh mục, tham số, giá và theo dõi toàn bộ nghiệp
      vụ.],
    [Có],

    [Nhân viên tư vấn],
    [Đặt hộ, khảo sát, nhận hoặc từ chối đơn, lập hợp đồng và phụ lục.],
    [Có],

    [Kế toán],
    [Ghi nhận thu, hoàn, quyết toán, chốt kỳ nguyên liệu và xem báo cáo.],
    [Có],

    [Thủ kho],
    [Nhập, kiểm kê nguyên liệu; nhập, xuất, thu hồi và kiểm đếm dụng cụ.],
    [Có],

    [Quản lý nhân sự],
    [Quản lý hồ sơ nhân viên và phân công công việc theo bữa.],
    [Có],

    [Nhân viên bếp, phục vụ, vận chuyển],
    [Thực hiện nhiệm vụ được phân công tại bữa tiệc.],
    [Không bắt buộc],

    [Nhà cung cấp],
    [Cung cấp nguyên liệu hoặc dụng cụ; thông tin được ghi trên phiếu nhập.],
    [Không],

    [Dịch vụ thanh toán],
    [Thông báo kết quả thanh toán trực tuyến cho hệ thống.],
    [Tích hợp],
  ),
  caption: [Các đối tượng liên quan đến hệ thống],
)

===== Đối tượng thông tin

#figure(
  table(
    columns: (auto, 1fr),
    align: left,
    table.header([*Đối tượng*], [*Mục đích quản lý*]),
    [Món ăn, thực đơn],
    [Thông tin món, định lượng và tập hợp món gợi ý để đặt theo bàn ăn.],

    [Nguyên liệu],
    [Thông tin nguyên liệu, giá, phiếu nhập và kiểm kê cuối tháng.],

    [Dụng cụ và dịch vụ],
    [Danh mục dụng cụ, định mức, giá bồi thường và các dịch vụ đi kèm bữa
      tiệc.],

    [Đơn đặt và bữa tiệc],
    [Yêu cầu của khách; mỗi bữa có thời gian, địa điểm, quy mô và khảo sát
      riêng.],

    [Hợp đồng và phụ lục],
    [Nội dung, giá và điều khoản đã chốt; các thay đổi được xác nhận về sau.],

    [Giao dịch và quyết toán],
    [Các khoản thu, hoàn và số dư cần xử lý theo từng bữa.],

    [Nhân sự và phân công],
    [Hồ sơ, vị trí và thời gian làm việc của người được phân công.],

    [Phiếu dụng cụ],
    [Thông tin nhập, xuất, thu hồi, kiểm đếm và xử lý dụng cụ hư hỏng.],

    [Đánh giá và báo cáo],
    [Nhận xét sau bữa và dữ liệu tổng hợp phục vụ quản lý.],
  ),
  caption: [Các nhóm thông tin chính],
)

Một bàn ăn chuẩn dùng để tính giá và định lượng cho 10 suất; số bàn bố trí thực
tế được ghi riêng và không vượt số bàn ăn. Hệ thống không coi số bàn ăn là số
bàn ghế bố trí đồng thời @mastercookvn-specification.

==== Danh sách yêu cầu phần mềm

Bảng sau tổng hợp các nhóm yêu cầu để trình bày phạm vi, không thay thế danh mục
ca sử dụng trong tài liệu đặc tả. Các mã BM và QĐ cũ chưa có biểu mẫu hoặc quy
định được xác nhận trong báo cáo không được xem là biểu mẫu đã xây dựng.

#figure(
  table(
    columns: (auto, 1fr, 1fr),
    align: left,
    table.header([*STT*], [*Nhóm yêu cầu*], [*Nội dung, biểu mẫu liên quan*]),
    [1],
    [Quản lý tài khoản và danh mục],
    [Khách hàng, món ăn, thực đơn, dịch vụ và tham số],

    [2],
    [Tiếp nhận đặt tiệc],
    [Đơn đặt @order-form, khảo sát @survey-form; quy định @order-rules,
      @survey-rules và kiểm tra nguồn lực],

    [3],
    [Hợp đồng và thanh toán],
    [Hợp đồng @contract-form, giao dịch @payment-form, phụ lục @addendum-form,
      kết quả hủy @cancellation-form; quy định @contract-rules, @payment-rules,
      @addendum-rules, @cancellation-rules],

    [4], [Nhân sự và vận hành], [Phân công @staff-form, quy định @staff-rules],
    [5],
    [Nguyên liệu],
    [Nhập @ingredient-purchase-form, kiểm kê @inventory-form, chốt kỳ
      @period-form và đề xuất giá @price-form],

    [6],
    [Dụng cụ],
    [Nhập @equipment-purchase-form, xuất @equipment-issue-form, kiểm đếm
      @equipment-count-form],

    [7],
    [Quyết toán và báo cáo],
    [Quyết toán @settlement-form, đánh giá @review-form và báo cáo
      @report-form],
  ),
  caption: [Các nhóm yêu cầu phần mềm],
)

#include "reference-catalog.typ"

=== Biểu mẫu và quy định

Các biểu mẫu dưới đây minh họa thông tin và xử lý được đặc tả; tài liệu nguồn
không quy định mẫu giao diện hoặc mẫu in cố định. Giao dịch hoàn được ghi nhận
trong hồ sơ thanh toán, không lập biểu mẫu hoàn riêng
@mastercookvn-specification.

#include "business-forms.typ"
