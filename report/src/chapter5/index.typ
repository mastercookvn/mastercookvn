= Tổng kết

== Kết quả đạt được

Nhóm đã xây dựng đặc tả cho quy trình từ đặt tiệc đến quyết toán, thiết kế mô
hình dữ liệu và xây dựng giao diện cho khách hàng và nhân viên. Danh mục món
phục vụ trên trang khách đã đọc dữ liệu từ API; luồng đặt tiệc và hợp đồng còn
đang tích hợp với máy chủ.

- *Link Website*: #link(
    "https://mastercookvn.kevinnitro.id.vn",
  )[`https://mastercookvn.kevinnitro.id.vn`].
- *Mã nguồn:* #link(
    "https://github.com/mastercookvn/mastercookvn",
  )[`https://github.com/mastercookvn/mastercookvn`].
- *Play list video demo*: #link(
    "https://youtube.com/playlist?list=PLMMqGTf9WlKM&si=xBOZDV_atcIVHfdc",
  )[`https://youtube.com/playlist?list=PLMMqGTf9WlKM&si=xBOZDV_atcIVHfdc`].
- *Link Docs*: #link(
    "https://mastercookvn.github.io/mastercookvn",
  )[`https://mastercookvn.github.io/mastercookvn`].

== Ưu khuyết điểm

=== Ưu điểm

- *Bao quát quy trình nghiệp vụ:* Đặc tả kết nối các bước từ đặt tiệc, khảo sát,
  lập hợp đồng đến chuẩn bị, phục vụ và quyết toán; đồng thời xác định trách
  nhiệm của khách hàng và từng nhóm nhân viên.
- *Phù hợp với tiệc nhiều bữa:* Thiết kế một hợp đồng cho nhiều bữa, mỗi bữa có
  thời gian, địa điểm, thực đơn và nguồn lực riêng. Việc phân bổ thu, hoàn và
  quyết toán theo bữa giúp xử lý khi chỉ một phần hợp đồng được điều chỉnh hoặc
  hủy.
- *Chú trọng quản lý nguồn lực và chi phí:* Đặc tả xem xét thời gian sử dụng
  dụng cụ, nhu cầu nhân sự và các lịch trùng nhau; đồng thời phân biệt kiểm kê
  nguyên liệu theo tháng với việc quản lý xuất, thu hồi dụng cụ theo bữa. Giá và
  nội dung hợp đồng được chốt để bảo toàn thông tin đã thỏa thuận.
- *Thuận lợi cho phát triển tiếp:* Giao diện, máy chủ, cơ sở dữ liệu và kho lưu
  trữ được tách theo vai trò. Các quy tắc, tham số và mô hình dữ liệu được mô tả
  trong tài liệu làm cơ sở thống nhất cho việc triển khai và kiểm thử.

=== Khuyết điểm

- *Chưa hoàn thiện toàn bộ quy trình:* Đặt tiệc, hợp đồng, thanh toán và báo cáo
  còn dùng dữ liệu thay thế hoặc chưa có điểm truy cập API hoàn chỉnh; vì vậy
  chưa thể kết luận quy trình từ đặt tiệc đến quyết toán đã vận hành xuyên suốt.
  Chức năng tải tệp lên kho đối tượng cũng chưa hoàn chỉnh.
- *Chưa đủ cơ sở đánh giá vận hành:* Các tình huống nghiệp vụ liên quan đến giữ
  chỗ, thay đổi, hủy và hoàn tiền chưa được kiểm chứng xuyên suốt. Chưa có kết
  quả kiểm thử tổng hợp để đánh giá độ ổn định và mức độ đáp ứng khi triển khai
  thực tế.
- *Giới hạn về bảo mật và quyền riêng tư:* Phương án liên kết hồ sơ theo số điện
  thoại và tên không xác minh quyền sở hữu số điện thoại. Theo thiết kế hiện
  tại, tệp trong kho công khai có thể được truy cập trực tiếp khi biết đường
  dẫn, kể cả bản hợp đồng ký giấy và chứng từ.
- *Một số công việc vẫn thủ công:* Nhân viên nhập khoảng cách, đánh giá địa điểm
  và liên hệ với các bên ngoài hệ thống. Nguyên liệu được đối chiếu theo kỳ,
  không theo dõi chi phí tiêu thụ thực tế cho từng bữa.
- *Hạn chế trong hỗ trợ tác nghiệp và phân tích:* Giao diện quản lý chưa hỗ trợ
  đầy đủ việc sắp xếp, lọc danh sách đơn theo các tiêu chí phù hợp với nhu cầu
  của nhân sự. Khả năng theo dõi biến động giá món ăn và phân tích mức độ được
  lựa chọn của từng món còn hạn chế.
- *Chưa hỗ trợ tổng hợp nguyên liệu theo bữa:* Giao diện chưa cung cấp bảng tổng
  hợp nhu cầu nguyên liệu dự kiến theo thực đơn và quy mô từng bữa, gây khó khăn
  cho bộ phận bếp khi chuẩn bị mua sắm và chế biến.

== Hướng phát triển

- Hoàn thiện máy chủ và tích hợp giao diện cho các nghiệp vụ còn thiếu, ưu tiên
  đặt tiệc, hợp đồng, thanh toán, phân công, quyết toán và báo cáo theo đặc tả.
  Hoàn thiện tải và quản lý tệp đính kèm.
- Xây dựng bộ kiểm thử từ đơn vị đến tích hợp và kiểm thử xuyên suốt; tập trung
  vào hết hạn giữ chỗ, trùng lịch nhân sự hoặc dụng cụ, sửa/hủy từng bữa, phân
  bổ thu hoàn và xử lý thông báo thanh toán lặp lại. Bổ sung kết quả kiểm thử và
  đánh giá với người dùng trước khi đưa vào vận hành.
- Rà soát rủi ro liên kết hồ sơ, xác thực và quyền truy cập tệp; nghiên cứu cơ
  chế xác minh số điện thoại và lưu trữ riêng tư cho tài liệu nhạy cảm. Các thay
  đổi vượt phạm vi hiện tại cần được thống nhất về nghiệp vụ trước khi áp dụng.
- Hoàn thiện sao lưu, phục hồi dữ liệu và tệp; theo dõi hệ thống trong quá trình
  vận hành. Trên cơ sở phản hồi thực tế, xem xét mở rộng báo cáo hoặc hỗ trợ
  xuất dữ liệu, sau khi xác định lại nhu cầu và phạm vi.
- Cải thiện giao diện tác nghiệp bằng cách bổ sung khả năng sắp xếp, lọc đơn
  theo các trường thông tin phù hợp; đồng thời phát triển báo cáo phân tích biến
  động giá và mức độ được lựa chọn của các món ăn, hỗ trợ công tác quản lý thực
  đơn.
- Xây dựng giao diện tổng hợp lượng nguyên liệu dự kiến cho từng bữa dựa trên
  định lượng món và quy mô phục vụ, hỗ trợ bộ phận bếp lập kế hoạch mua sắm và
  chế biến.
