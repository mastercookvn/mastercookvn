---
order: 10
---

# Use Case Specifications

## UC-HD-01: Prepare and issue contract {#uc-hd-01}

| Field          | Content                                                                                              |
| -------------- | ---------------------------------------------------------------------------------------------------- |
| Name           | Prepare and issue contract                                                                           |
| Tên tiếng Việt | Lập và phát hành hợp đồng                                                                            |
| Actor          | Consultant                                                                                           |
| Goal           | Chốt nội dung, giá các bữa thành một hợp đồng chung chờ khách xác nhận và cọc.                       |
| Trigger        | Tư vấn xác nhận nhận đơn (UC-DT-05); hệ thống phát hành ngay trong cùng thao tác.                    |
| Preconditions  | Đơn ACCEPTED, giữ tạm còn hạn.                                                                       |
| Postconditions | Hợp đồng AWAITING_CONFIRMATION_AND_DEPOSIT với bản chốt nội dung/giá, hạn 24 giờ, mức cọc tối thiểu. |
| Relationships  | Sau UC-DT-05; tiếp theo UC-HD-02, UC-HD-03/UC-HD-04.                                                 |
| Rules          | BR01, BR04, BR07, BR08                                                                               |

**Luồng chính**

1. Hệ thống sinh hợp đồng từ đơn: bên A, khách, từng bữa (thời gian, địa điểm, bàn ăn, bàn bố trí, món, dịch vụ, phụ thu), điều khoản cọc/sửa/hủy/bồi thường.
2. Phụ thu thỏa thuận và phí vận chuyển đã nhập lúc khảo sát (UC-DT-03), trước khi nhận đơn.
3. Hệ thống tính tổng từng bữa, tổng hợp đồng, cọc tối thiểu 50% (TS02), hạn cọc = hạn giữ tạm 24 giờ (TS06). Hiệu lực báo giá 7 ngày (TS05) không gia hạn giữ chỗ hoặc thời hạn ký/cọc TS06.
4. Hệ thống phát hành tự động cùng lúc nhận đơn; không có bước phát hành riêng.
   API `POST /orders/{orderId}/acceptance` nhận điều khoản và phụ thu thỏa thuận.
   `POST /orders/{orderId}/contract` chỉ là compatibility adapter vào cùng giao dịch;
   không route nào nhận đơn mà chưa phát hành hợp đồng. Mỗi route giữ response projection hiện có.
5. Hệ thống lưu bản chốt (tên, lượng, đơn giá, thuế, phụ thu, giá bồi thường dụng cụ), không đổi theo danh mục sau này.
6. Hợp đồng hiện trong hồ sơ khách (UC-DT-06); tư vấn báo khách qua Zalo/điện thoại.

**Luồng thay thế**

- 6a. Khách không có tài khoản: tư vấn in hợp đồng để ký tại quầy (UC-HD-02).

**Ngoại lệ**

- 4e. Giữ tạm đã hết hạn: không phát hành; đơn EXPIRED, phải tạo lại hoặc nhận lại.

## UC-HD-02: Confirm contract {#uc-hd-02}

| Field          | Content                                                                 |
| -------------- | ----------------------------------------------------------------------- |
| Name           | Confirm contract                                                        |
| Tên tiếng Việt | Xác nhận hợp đồng                                                       |
| Actor          | Customer, Consultant                                                    |
| Goal           | Lưu sự đồng ý của khách với bản hợp đồng đã chốt.                       |
| Trigger        | Hợp đồng đã phát hành.                                                  |
| Preconditions  | Hợp đồng AWAITING_CONFIRMATION_AND_DEPOSIT, còn hạn.                    |
| Postconditions | Lưu xác nhận; nếu đủ cọc thì hợp đồng ACTIVE, giữ tạm thành chính thức. |
| Relationships  | Song song với UC-HD-03/UC-HD-04, thứ tự tùy ý.                          |
| Rules          | BR02, BR07, BR08                                                        |

**Luồng chính**

1. Khách mở hợp đồng từ UC-DT-06.
2. Hệ thống hiển thị bản chốt, hạn cọc, mức cọc tối thiểu.
3. Khách chọn đồng ý.
4. Hệ thống lưu phương thức online, tài khoản, thời điểm, phiên bản nội dung.
5. Hệ thống kiểm tra cọc: đủ tổng cọc và mức cọc phân bổ bắt buộc của từng bữa thì chuyển ACTIVE, bữa CONFIRMED, giữ chính thức.

Mức cọc bắt buộc của hợp đồng được phân bổ theo giá trị từng bữa bằng VNĐ nguyên:
lấy phần nguyên trước, phân phối phần còn lại theo phần lẻ giảm dần, hòa thì UUID bữa tăng dần.
Tổng ngưỡng từng bữa luôn bằng ngưỡng hợp đồng; thu dồn vào một bữa không thay thế cọc của bữa khác.
Xác nhận và thu tiền có thể đến theo thứ tự bất kỳ nhưng phải đủ điều kiện trước hạn giữ tạm.

**Luồng thay thế**

- 1a. Ký giấy tại quầy: tư vấn mở hợp đồng, upload bản ký, nhập người ký, thời điểm; tiếp bước 5.
- 5a. Chưa đủ cọc: giữ AWAITING_CONFIRMATION_AND_DEPOSIT, hiển thị số cần thu.

**Ngoại lệ**

- 1e. Hết hạn: hợp đồng EXPIRED, không xác nhận được (BR07).
- 1f. Ký giấy chưa có file: không ghi đã ký.

## UC-HD-03: Pay online {#uc-hd-03}

| Field          | Content                                                                           |
| -------------- | --------------------------------------------------------------------------------- |
| Name           | Pay online                                                                        |
| Tên tiếng Việt | Thanh toán online                                                                 |
| Actor          | Customer, Payment service                                                         |
| Goal           | Khách trả cọc, cọc bổ sung hoặc phần còn lại qua QR/online.                       |
| Trigger        | Khách chọn thanh toán trên hợp đồng/bữa.                                          |
| Preconditions  | Có số tiền cần thu; hợp đồng chưa hết hạn/hủy.                                    |
| Postconditions | Giao dịch SUCCEEDED ghi đúng một lần, phân bổ theo bữa; số dư, hiệu lực cập nhật. |
| Relationships  | Gọi từ UC-HD-02, UC-HD-05, UC-HD-08.                                              |
| Rules          | BR01, BR08, BR11                                                                  |

**Luồng chính**

1. Hệ thống hiển thị số cần thu: cọc (50–100% tổng theo TS02, TS03), cọc bổ sung, hoặc số dư quyết toán.
2. Khách chọn số tiền (với cọc: trong dải 50–100%).
3. Hệ thống tạo yêu cầu PENDING với mã tham chiếu, phân bổ dự kiến theo giá trị bữa, có hiệu lực TS07. Bản học tập trả dữ liệu form đã ký để mở SePay Payment Gateway Sandbox.
4. Khách bấm **Thanh toán** và thực hiện thanh toán mô phỏng tại cổng Sandbox, không chuyển tiền thật.
5. Dịch vụ thanh toán gửi thông báo kết quả.
6. Hệ thống kiểm tra nguồn, môi trường, mã tham chiếu, mã giao dịch, số tiền, tiền tệ và trạng thái IPN; ghi SUCCEEDED đúng một lần, phân bổ. Chuyển hướng trình duyệt chỉ dùng để đọc lại trạng thái.
7. Hệ thống tính lại số dư; với cọc: đủ xác nhận + cọc thì ACTIVE.

**Luồng thay thế**

- 5a. Thanh toán thất bại/hủy: giao dịch FAILED, khách thử lại.
- 7a. Thanh toán cọc bổ sung phụ lục: đủ thì áp dụng phụ lục (UC-HD-05).

**Ngoại lệ**

- 5e. Khách báo đã trả nhưng không có thông báo: không công nhận; chuyển UC-HD-04 nếu có chứng từ.
- 6e. Thông báo lặp cùng mã: không ghi thêm.
- 6f. Tiền về sau khi hợp đồng EXPIRED: ghi giao dịch, không khôi phục chỗ, báo kế toán hoàn (UC-HD-07).

## UC-HD-04: Record manual payment {#uc-hd-04}

| Field          | Content                                                                        |
| -------------- | ------------------------------------------------------------------------------ |
| Name           | Record manual payment                                                          |
| Tên tiếng Việt | Ghi nhận thanh toán thủ công                                                   |
| Actor          | Accountant                                                                     |
| Goal           | Ghi tiền mặt/chuyển khoản ngoài luồng QR.                                      |
| Trigger        | Khách trả tiền mặt hoặc chuyển khoản trực tiếp.                                |
| Preconditions  | Có số tiền cần thu; kế toán đã nhận tiền thực tế.                              |
| Postconditions | Giao dịch SUCCEEDED có bằng chứng, phân bổ theo bữa; số dư, hiệu lực cập nhật. |
| Relationships  | Thay thế UC-HD-03.                                                             |
| Rules          | BR01, BR08, BR11                                                               |

**Luồng chính**

1. Kế toán tìm hợp đồng (UC-DT-06).
2. Hệ thống hiển thị số cần thu theo loại (cọc / cọc bổ sung / quyết toán).
3. Kế toán nhập số tiền, phương thức, ngày nhận, mã chứng từ, đính kèm ảnh (nếu có).
4. Hệ thống đề xuất phân bổ theo bữa; kế toán xác nhận.
5. Hệ thống ghi SUCCEEDED, tính lại số dư, hiệu lực như UC-HD-03 bước 7.

**Luồng thay thế**

- 4a. Kế toán chỉnh phân bổ: tổng phân bổ phải bằng số tiền.

**Ngoại lệ**

- 3e. Số tiền không dương hoặc trùng mã chứng từ: không ghi.
- 5e. Hợp đồng EXPIRED: ghi tiền, không khôi phục chỗ; tạo khoản phải hoàn.

## UC-HD-05: Adjust meal by addendum {#uc-hd-05}

| Field          | Content                                                                          |
| -------------- | -------------------------------------------------------------------------------- |
| Name           | Adjust meal by addendum                                                          |
| Tên tiếng Việt | Điều chỉnh bữa bằng phụ lục                                                      |
| Actor          | Customer, Consultant                                                             |
| Goal           | Đổi món hoặc số bàn ăn của một bữa mà không sửa đè hợp đồng gốc.                 |
| Trigger        | Khách yêu cầu đổi qua Zalo/điện thoại; tư vấn lập phụ lục.                       |
| Preconditions  | Hợp đồng ACTIVE; bữa CONFIRMED, chưa diễn ra; không có phụ lục chờ khác cho bữa. |
| Postconditions | Phụ lục APPLIED, bữa và giữ tài nguyên cập nhật; các bữa khác giữ nguyên.        |
| Relationships  | Include UC-DT-04 khi tăng bàn. Có thể gọi UC-HD-03/UC-HD-04 thu cọc bổ sung.     |
| Rules          | BR09                                                                             |

**Luồng chính**

1. Tư vấn chọn hợp đồng, chọn bữa.
2. Tư vấn nhập thay đổi: thay món (không tăng số món) và/hoặc số bàn ăn.
3. Hệ thống kiểm tra hạn: đổi món còn ≥ 5 ngày (TS11), đổi bàn còn ≥ 3 ngày (TS12); giảm ≤ 15% số bàn ký ban đầu (TS13, làm tròn xuống).
4. Tăng bàn: hệ thống chạy UC-DT-04.
5. Hệ thống tính chênh lệch: món thay dùng giá mới đã thỏa thuận do tư vấn nhập; món không đổi giữ giá đang áp dụng. Chính sách thuế/phụ thu lấy từ bản hợp đồng đã phát hành. Cọc bổ sung = 50% phần tăng nếu tăng > 3 bàn.
6. Hệ thống lập phụ lục trước/sau, chênh lệch, cọc bổ sung; trạng thái PENDING.
7. Khách xác nhận online (hoặc tư vấn upload phụ lục ký giấy).
8. Không cần cọc bổ sung: hệ thống kiểm tra lại trạng thái bữa, hạn thay đổi, phiên bản nội dung và tài nguyên; cập nhật bữa, nghĩa vụ và giữ trong một giao dịch, phụ lục APPLIED. Khi giảm bàn ăn, số bàn bày được giảm về mức không vượt số bàn ăn mới; không tăng số bàn bày tự động.

**Luồng thay thế**

- 5a. Giảm bàn làm dư tiền: không hoàn ngay, đối trừ ở UC-HD-08.
- 7a. Khách không đồng ý: tư vấn hủy phụ lục (CANCELLED), bữa giữ nguyên.
- 8a. Cần cọc bổ sung: phụ lục AWAITING_EXTRA_DEPOSIT; thu qua UC-HD-03/UC-HD-04 rồi tiếp bước 8.
- 8b. Cọc bổ sung là phần thu ròng tăng thêm sau lúc lập phụ lục: mốc đủ tiền bằng tiền thu ròng của bữa tại thời điểm lập cộng cọc bổ sung. Tiền đã trả trước đó không tự thay thế khoản bổ sung. Có thể thu trước hoặc sau xác nhận; chỉ áp dụng một lần khi cả hai điều kiện đủ.
- 8c. Hủy phụ lục chưa áp dụng không giải phóng giữ của hợp đồng gốc và không xóa lịch sử xác nhận, thu tiền.

**Ngoại lệ**

- 2e. Dời ngày, thêm món mới, đổi dịch vụ ngoài hợp đồng: không hỗ trợ.
- 3e. Quá hạn hoặc giảm vượt 15%: từ chối thay đổi đó.
- 4e. Không đủ tài nguyên khi tăng: từ chối phần tăng.
- 8e. Không còn đủ tài nguyên, quá hạn hoặc bữa thay đổi trước khi áp dụng: không áp dụng, báo tư vấn. Nếu đã nhận tiền thực tế thì vẫn ghi nhận giao dịch; phụ lục trả lý do chặn áp dụng để tư vấn xử lý, không rollback xóa khoản tiền đã nhận.

## UC-HD-06: Cancel meal or contract {#uc-hd-06}

| Field          | Content                                                                                                                                              |
| -------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| Name           | Cancel meal or contract                                                                                                                              |
| Tên tiếng Việt | Hủy bữa hoặc hợp đồng                                                                                                                                |
| Actor          | Customer, Consultant                                                                                                                                 |
| Goal           | Dừng phục vụ bữa được chọn, tính nghĩa vụ hoàn theo thời điểm yêu cầu.                                                                               |
| Trigger        | Khách yêu cầu hủy.                                                                                                                                   |
| Preconditions  | Bữa chưa bắt đầu phục vụ, chưa hủy.                                                                                                                  |
| Postconditions | Bữa CANCELLED, nhả giữ dụng cụ chưa xuất, hủy phân công, có khoản hoàn/giữ lại; bữa khác tiếp tục. Dụng cụ đã xuất vẫn phải thu hồi và bảo đảm TS19. |
| Relationships  | Có khoản phải hoàn thì tiếp UC-HD-07.                                                                                                                |
| Rules          | BR01, BR08, BR10, BR11                                                                                                                               |

**Luồng chính**

1. Khách (từ UC-DT-06) hoặc tư vấn chọn một/nhiều bữa cần hủy.
2. Hệ thống lưu thời điểm yêu cầu.
3. Hệ thống tính từng bữa: căn cứ cọc = min(TS02 × giá trị bữa hiện hành, tiền đã thu còn phân bổ cho bữa), TS02 mặc định 50%; phần trả trước vượt căn cứ được hoàn 100%. Áp bậc hoàn theo thời điểm yêu cầu (TS14: $\ge 30$ ngày hoàn 100% cọc bắt buộc với phí 0đ; 15–<30 ngày hoàn 50%; < 15 ngày hoặc đến giờ tiệc khách vắng mặt hoàn 0%).
4. Hệ thống hiển thị tiền hoàn, tiền giữ lại từng bữa và tổng.
5. Khi đã thu tiền: khách sở hữu đơn hoặc tư vấn xác nhận preview trong 15 phút. Preview giữ
   requestedAt và kết quả bất biến; hết hạn hoặc có thay đổi thu/hoàn, giá trị, nghĩa vụ hay trạng
   thái bữa thì từ chối xác nhận và yêu cầu tạo preview mới, không âm thầm đổi số tiền khi xác nhận.
6. Hệ thống chuyển bữa CANCELLED, nhả giữ dụng cụ chưa xuất, hủy phân công, ghi nghĩa vụ hoàn; dụng cụ đã xuất vẫn theo dõi thu hồi/kiểm đếm và khung vệ sinh TS19.
7. Mọi bữa đều hủy: hợp đồng CANCELLED, tiếp tục theo dõi hoàn.

**Luồng thay thế**

- 1a. Hủy cả hợp đồng: chọn tất cả bữa chưa thực hiện; bữa đã thực hiện giữ quyết toán.
- 1b. Đến giờ tiệc khách vắng mặt: tư vấn ghi trên cùng màn hủy, chọn trường hợp "Khách vắng mặt"; cọc bắt buộc hoàn 0%, phần trả trước vượt căn cứ vẫn hoàn đủ (BR10).
- 3a. Chưa thu tiền cho các bữa được chọn: hủy miễn phí ngay trong command tạo yêu cầu,
  không cần xác nhận thứ hai hay duyệt nhân viên; nếu là toàn bộ đơn thì đơn CANCELLED.
- 1c. Đơn PENDING chưa có hợp đồng: chỉ rút toàn bộ đơn, chọn đủ tất cả bữa. Rút một phần bị từ chối.
- 6a. Đã xuất dụng cụ: vẫn phải thu hồi, kiểm đếm (UC-KHO-07).

**Ngoại lệ**

- 1e. Bữa đang phục vụ hoặc đã xong: không hủy.
- 3e. Không lấy thời điểm nhân viên xử lý để đổi bậc hoàn; không hoàn vượt tiền đã thu.

## UC-HD-07: Record refund {#uc-hd-07}

| Field          | Content                                                                         |
| -------------- | ------------------------------------------------------------------------------- |
| Name           | Record refund                                                                   |
| Tên tiếng Việt | Ghi nhận hoàn tiền                                                              |
| Actor          | Accountant                                                                      |
| Goal           | Ghi khoản đã trả lại khách kèm bằng chứng.                                      |
| Trigger        | Có khoản phải hoàn do hủy, quyết toán dư hoặc tiền về sau hết hạn.              |
| Preconditions  | Có số phải hoàn > 0.                                                            |
| Postconditions | Giao dịch hoàn SUCCEEDED, phân bổ bữa, có biên nhận/bằng chứng; số dư cập nhật. |
| Relationships  | Gọi từ UC-HD-06, UC-HD-08.                                                      |
| Rules          | BR10, BR11                                                                      |

**Luồng chính**

1. Kế toán mở danh sách khoản phải hoàn (dashboard hoặc UC-DT-06).
2. Kế toán trả tiền cho khách ngoài hệ thống (tiền mặt/chuyển khoản).
3. Kế toán nhập số tiền, phương thức, ngày, đính kèm biên nhận (file Word ký/ảnh chuyển khoản).
4. Hệ thống ghi giao dịch hoàn mới, phân bổ bữa, tính lại số dư.
5. Trước khi ghi, hệ thống khóa nghĩa vụ hiện tại và kiểm tra từng phân bổ không vượt số còn phải hoàn của chính bữa đó. Bữa đã hủy dùng nghĩa vụ giữ lại sau hủy cộng khoản thu thêm đã thỏa thuận và bồi thường dụng cụ đã xác nhận, không dùng lại giá trị phục vụ cũ.

**Luồng thay thế**

- 3a. Hoàn nhiều lần: mỗi lần một giao dịch; khoản đóng khi đủ.
- 3b. Gửi lại cùng khóa và cùng nội dung: trả giao dịch đã ghi, không hoàn lần hai. Cùng khóa khác nội dung hoặc mã chứng từ đã dùng: từ chối.
- 4a. Tiền thực tế về muộn cho bữa hủy hoặc hợp đồng đã kết thúc: vẫn ghi nhận tiền và tính lại khoản phải hoàn, không khôi phục bữa hay giữ tài nguyên. Hoàn tiền không tự chuyển bữa CANCELLED thành COMPLETED.

**Ngoại lệ**

- 3e. Số hoàn vượt số còn phải hoàn hoặc thiếu bằng chứng: không ghi.

## UC-HD-08: Settle meal and complete contract {#uc-hd-08}

| Field          | Content                                                                                                                                                                                                  |
| -------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Name           | Settle meal and complete contract                                                                                                                                                                        |
| Tên tiếng Việt | Quyết toán bữa và hoàn tất hợp đồng                                                                                                                                                                      |
| Actor          | Accountant                                                                                                                                                                                               |
| Goal           | Đối trừ tiền đúng một lần, đóng bữa và hợp đồng khi hết nghĩa vụ.                                                                                                                                        |
| Trigger        | Bữa AWAITING_SETTLEMENT, hoặc bữa CANCELLED còn nghĩa vụ tiền.                                                                                                                                           |
| Preconditions  | Đã kiểm đếm dụng cụ (nếu có xuất).                                                                                                                                                                       |
| Postconditions | Số dư bữa = 0, quyết toán CLOSED; bữa đã phục vụ chuyển COMPLETED, bữa hủy giữ CANCELLED. Hợp đồng hủy toàn bộ giữ CANCELLED; hợp đồng có phục vụ chỉ COMPLETED khi mọi bữa đã xử lý và quyết toán đóng. |
| Relationships  | Số dư dương: UC-HD-03/UC-HD-04. Âm: UC-HD-07.                                                                                                                                                            |
| Rules          | BR01, BR11, BR13                                                                                                                                                                                         |

**Luồng chính**

1. Kế toán chọn bữa cần quyết toán.
2. Hệ thống tổng hợp: giá trị bữa hiện hành (gồm phụ lục), bồi thường dụng cụ, tiền đã thu và đã hoàn phân bổ cho bữa.
3. Hệ thống tính số dư = tổng quyết toán − thu + hoàn; lập phiếu quyết toán.
4. Số dư = 0: kế toán xác nhận, quyết toán CLOSED; bữa đã phục vụ chuyển COMPLETED, bữa đã hủy giữ CANCELLED.
5. Hệ thống kiểm tra mọi bữa đã COMPLETED/CANCELLED, kiểm đếm đủ và quyết toán CLOSED với số dư 0: hợp đồng COMPLETED nếu có bữa đã phục vụ; nếu tất cả bữa đều hủy thì hợp đồng giữ CANCELLED.

**Luồng thay thế**

- 1a. Bữa CANCELLED: dùng nghĩa vụ sau hủy thay giá trị bữa; khi số dư về 0 (và đã kiểm đếm nếu có xuất dụng cụ) hệ thống tự đóng quyết toán, không cần kế toán xác nhận; bữa giữ CANCELLED và không mở đánh giá.
- 1b. Tiền về sau khi quyết toán đã đóng (ví dụ thông báo thanh toán đến muộn): số dư khác 0 thì quyết toán mở lại để thu hoặc hoàn tiếp.
- 4a. Số dư dương: thu phần còn lại qua UC-HD-03/UC-HD-04, rồi bước 4.
- 4b. Số dư âm: ghi hoàn qua UC-HD-07, rồi bước 4.
- 5a. Còn bữa tương lai: hợp đồng giữ ACTIVE.

**Ngoại lệ**

- 2e. Bữa có xuất dụng cụ chưa kiểm đếm: không quyết toán.
- 4e. Chưa thu/hoàn đủ: không đóng; không ghi công nợ trả chậm.
