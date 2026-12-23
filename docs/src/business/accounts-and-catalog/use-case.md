---
order: 10
---

# Use Case Specifications

## UC-TK-01: Register customer account {#uc-tk-01}

| Field          | Content                                                       |
| -------------- | ------------------------------------------------------------- |
| Name           | Register customer account                                     |
| Tên tiếng Việt | Đăng ký tài khoản khách                                       |
| Actor          | Customer                                                      |
| Goal           | Khách có tài khoản để tự đặt, xác nhận hợp đồng, xem lịch sử. |
| Trigger        | Khách chọn đăng ký.                                           |
| Preconditions  | Chưa đăng nhập.                                               |
| Postconditions | Có tài khoản khách gắn đúng một hồ sơ khách theo SĐT.         |
| Relationships  | —                                                             |
| Rules          | BR02                                                          |

**Luồng chính**

1. Khách nhập họ tên, SĐT, mật khẩu.
2. Hệ thống chuẩn hóa SĐT, kiểm tra SĐT chưa có tài khoản.
3. Hệ thống tìm hồ sơ khách theo SĐT; không có thì tạo hồ sơ mới.
4. Hệ thống tạo tài khoản, băm mật khẩu, liên kết hồ sơ.
5. Hệ thống đăng nhập khách, hiển thị đơn/hợp đồng của hồ sơ.

**Luồng thay thế**

- 3a. Đã có hồ sơ do tư vấn đặt hộ: liên kết hồ sơ đó, không tạo mới; khách thấy ngay đơn/hợp đồng chờ xác nhận.

**Approved profile-linking clarification (D1)**

For an existing Customer with the same canonical phone, compare names after trimming and collapsing
Unicode whitespace, ignoring case but preserving accents. A match reuses the existing profile and
its stored name without changing notes, address, or history. A mismatch returns 409
`CUSTOMER_PROFILE_CONFLICT`, reveals no existing profile details, and requires staff-assisted correction
outside the system. Public registration cannot select account/customer IDs or assign internal roles.
Already authenticated callers receive 409 `ALREADY_AUTHENTICATED`; successful registration returns
access and refresh tokens for automatic sign-in.

Without OTP, matching phone/name does not prove phone ownership. This remains an explicitly accepted
specification risk rather than an implemented verification mechanism.

**Ngoại lệ**

- 2e. SĐT sai định dạng hoặc đã có tài khoản: báo lỗi, không tạo.

## UC-TK-02: Sign in, sign out and change password {#uc-tk-02}

| Field          | Content                                                              |
| -------------- | -------------------------------------------------------------------- |
| Name           | Sign in, sign out and change password                                |
| Tên tiếng Việt | Đăng nhập, đăng xuất, đổi mật khẩu                                   |
| Actor          | Customer, Internal staff                                             |
| Goal           | Truy cập chức năng theo vai trò của tài khoản.                       |
| Trigger        | Người dùng chọn đăng nhập/đăng xuất/đổi mật khẩu.                    |
| Preconditions  | Có tài khoản đang hoạt động.                                         |
| Postconditions | Phiên đăng nhập mang tập vai trò của tài khoản; hoặc phiên kết thúc. |
| Relationships  | —                                                                    |
| Rules          | BR02                                                                 |

**Luồng chính**

1. Người dùng nhập SĐT, mật khẩu.
2. Hệ thống chuẩn hóa SĐT, kiểm tra mật khẩu và trạng thái tài khoản.
3. Hệ thống tạo phiên với hợp các vai trò được gán.
4. Hệ thống chuyển tới trang theo vai trò (khách: hồ sơ của tôi; nội bộ: dashboard).

**Luồng thay thế**

- 1a. Đổi mật khẩu: đã đăng nhập; nhập mật khẩu cũ, mới; hệ thống kiểm tra mật khẩu cũ, lưu mật khẩu mới.
- 1b. Đăng xuất: hệ thống hủy phiên.
- 1c. Quên mật khẩu: liên hệ nhân viên ngoài hệ thống, quản lý đặt lại qua UC-TK-03; không OTP/email.

**Ngoại lệ demo đã duyệt (học tập, profile `api`)**

- Swagger có nút theo role được cấu hình bằng UUID tài khoản hiện có, đăng nhập không cần mật khẩu.
- Khóa bản ghi account, kiểm tra `ACTIVE` và role thực tế rồi phát hành token thông thường;
  không tự tạo tài khoản hoặc cấp quyền. Thiếu mapping/tài khoản hoặc tài khoản bị khóa, mất role thì từ chối.
- Khách truy cập nhận toàn bộ quyền thật của tài khoản, kể cả ghi database, ở cả local và triển khai.
  Các kiểm tra role/ownership/token family không bị bỏ qua; không áp dụng đường demo trong `api-review`.
- Token chỉ giữ trong bộ nhớ trang Swagger; chuyển role/đăng xuất xóa bearer và thu hồi family cũ.
  Không tự refresh; tải lại trang mất token nhưng không tự thu hồi family.

**Ngoại lệ**

- 2e. Sai SĐT/mật khẩu hoặc tài khoản bị khóa: báo lỗi chung, không tạo phiên. Quá 5 lần nhập sai liên tiếp (TS27): hệ thống tạm khóa tài khoản để bảo mật.

**Password policy (UC-TK-01–03)**

- Newly set passwords require at least 8 Unicode code points and at most 72 UTF-8 bytes.
- Do not trim or normalize passwords; no uppercase or special-character requirement is imposed.
- Existing passwords shorter than 8 code points remain valid for sign-in when their hashes match.
  Sign-in still rejects passwords exceeding 72 UTF-8 bytes rather than truncating them.

**Approved password-change clarification**

- Change only the authenticated account's password after verifying its current password.
- An incorrect current password returns `400 CURRENT_PASSWORD_MISMATCH` without changing the hash,
  login-failure counter, or login families; it does not count as a TS27 sign-in failure.
- Success resets the login-failure counter and revokes every login family, including the current one.
  Return 204 without replacement tokens; the user must sign in again with the new password.
- Store the new hash, revoke families, and record the credential-free security event in one transaction.

## UC-TK-03: Manage internal accounts and permissions {#uc-tk-03}

| Field          | Content                                                                     |
| -------------- | --------------------------------------------------------------------------- |
| Name           | Manage internal accounts and permissions                                    |
| Tên tiếng Việt | Quản lý tài khoản nội bộ và phân quyền                                      |
| Actor          | Branch manager                                                              |
| Goal           | Cấp, thu hồi quyền dùng chức năng nội bộ.                                   |
| Trigger        | Có nhân viên cần tài khoản, đổi quyền, khóa hoặc đặt lại mật khẩu.          |
| Preconditions  | Quản lý đã đăng nhập.                                                       |
| Postconditions | Tài khoản và vai trò được cập nhật; thao tác sau kiểm tra theo vai trò mới. |
| Relationships  | —                                                                           |
| Rules          | BR02                                                                        |

**Luồng chính**

1. Quản lý mở danh sách tài khoản, tìm theo tên/SĐT.
2. Quản lý chọn tạo mới, nhập họ tên, SĐT, mật khẩu tạm.
3. Quản lý chọn một hoặc nhiều vai trò: Tư vấn, Kế toán, Thủ kho, Quản lý nhân sự, Quản lý cơ sở.
4. Hệ thống kiểm tra SĐT, lưu tài khoản và gán vai trò.

**Luồng thay thế**

- 2a. Sửa tài khoản có sẵn: đổi thông tin/vai trò, lưu.
- 2b. Khóa/mở khóa: tài khoản khóa không đăng nhập được, giữ lịch sử thao tác.
- 2c. Đặt lại mật khẩu: nhập mật khẩu tạm mới, báo nhân viên ngoài hệ thống.

**Ngoại lệ**

- 4e. SĐT đã thuộc tài khoản khác: không tạo trùng; mở tài khoản đó để thêm vai trò.
- 4f. Tự gỡ vai trò Quản lý cơ sở của tài khoản quản lý cuối cùng: từ chối.

**Approved administration clarification (D3/D4)**

- Administrative actions cannot remove or lock the last ACTIVE manager, including actions targeting
  another account. TS27 still locks any account reaching its failed-login threshold; managers are not exempt.
- Internal-account creation requires at least one internal role. Updates preserve an existing CUSTOMER
  role and Customer link; removing every internal role is valid only when CUSTOMER remains. These
  endpoints cannot grant CUSTOMER or change a linked Customer's canonical phone.
- Staff linking is optional and unique per account/profile. A supplied Staff profile must exist and
  cannot belong to another account. Do not create Staff automatically, infer roles from Staff positions,
  or require equal Staff/account phone numbers.

## UC-DM-01: Manage dish categories and dishes {#uc-dm-01}

| Field          | Content                                                     |
| -------------- | ----------------------------------------------------------- |
| Name           | Manage dish categories and dishes                           |
| Tên tiếng Việt | Quản lý loại món và món ăn                                  |
| Actor          | Branch manager                                              |
| Goal           | Duy trì món đang phục vụ để khách chọn, tạm tính.           |
| Trigger        | Thêm/sửa/ngưng món hoặc loại món.                           |
| Preconditions  | Đã đăng nhập đúng quyền.                                    |
| Postconditions | Món/loại món cập nhật, chỉ áp dụng cho tạm tính và đơn mới. |
| Relationships  | Giá gợi ý lấy từ UC-DM-03.                                  |
| Rules          | BR04                                                        |

**Luồng chính**

1. Quản lý chọn loại món (khai vị, món chính, lẩu, tráng miệng, đồ uống...) hoặc tạo loại mới.
2. Quản lý nhập tên món, loại, mô tả, ảnh.
3. Hệ thống hiển thị giá gợi ý/bàn ăn chuẩn từ định lượng (nếu có).
4. Quản lý chấp nhận giá gợi ý hoặc nhập giá bán khác.
5. Hệ thống lưu món ở trạng thái đang phục vụ.

**Nguồn ảnh món**

Ảnh là tùy chọn: món dùng `Attachment` qua `imageId`, URL bên ngoài qua
`externalImageUrl`, hoặc không có ảnh. Không cho phép đồng thời cả hai nguồn;
cơ sở dữ liệu ràng buộc tính loại trừ này. URL bên ngoài được lưu trực tiếp,
không thay cho object key và không cần tạo `Attachment` hay tài khoản tải lên.
Hệ thống không tải, proxy hoặc kiểm tra khả năng truy cập ảnh. Bản ký giấy và
chứng từ vẫn dùng `Attachment` trên object storage, không áp dụng ngoại lệ URL.

**Luồng thay thế**

- 2a. Sửa món: đổi thông tin/giá; hợp đồng đã chốt giữ giá cũ.
- 2b. Ngưng phục vụ: món ẩn khỏi tạm tính/đơn mới; trong cùng thao tác hệ thống tự ngưng các set đang phục vụ có chứa món và liệt kê các set đó để điều chỉnh (UC-DM-02). Set đang phục vụ luôn chỉ gồm món đang phục vụ.
- 2c. Ngưng loại món: món thuộc loại ẩn khỏi tạm tính/đơn mới (coi như ngưng phục vụ, trạng thái từng món giữ nguyên); hệ thống tự ngưng các set đang phục vụ có chứa món thuộc loại đó.
- 3a. Món chưa có định lượng: không có giá gợi ý, quản lý nhập giá tay.

**Ngoại lệ**

- 5e. Thiếu tên/loại hoặc giá không dương: không lưu.
- 5g. Loại món đã ngưng: không tạo món mới hoặc chuyển món vào loại đó; món đang thuộc loại vẫn được sửa.
- 5f. Xóa món/loại đã dùng trong đơn hoặc hợp đồng: chỉ cho ngưng, không xóa.

## UC-DM-02: Manage menu sets {#uc-dm-02}

| Field          | Content                                   |
| -------------- | ----------------------------------------- |
| Name           | Manage menu sets                          |
| Tên tiếng Việt | Quản lý set thực đơn                      |
| Actor          | Branch manager                            |
| Goal           | Có set món gợi ý sẵn để khách chọn nhanh. |
| Trigger        | Tạo/sửa/ngưng set.                        |
| Preconditions  | Có món đang phục vụ.                      |
| Postconditions | Set cập nhật, giá set bằng tổng giá món.  |
| Relationships  | —                                         |
| Rules          | BR04                                      |

**Luồng chính**

1. Quản lý nhập tên set, mô tả.
2. Quản lý chọn các món đang phục vụ.
3. Hệ thống tính giá set/bàn ăn chuẩn = tổng giá bán các món.
4. Quản lý lưu set ở trạng thái đang phục vụ.

**Luồng thay thế**

- 2a. Sửa set: thêm/bớt món, hệ thống tính lại giá.
- 2b. Ngưng set: ẩn khỏi tạm tính/đơn mới.

**Ngoại lệ**

- 2e. Chọn món đã ngưng hoặc thuộc loại món đã ngưng: không cho thêm.
- 4e. Set chứa món đã ngưng hoặc thuộc loại món đã ngưng: không cho bật phục vụ tới khi bỏ món đó.

## UC-DM-03: Manage ingredients and recipes {#uc-dm-03}

| Field          | Content                                                          |
| -------------- | ---------------------------------------------------------------- |
| Name           | Manage ingredients and recipes                                   |
| Tên tiếng Việt | Quản lý nguyên liệu và định lượng món                            |
| Actor          | Branch manager                                                   |
| Goal           | Có giá nguyên liệu hiện hành và công thức để tính giá gợi ý món. |
| Trigger        | Thêm nguyên liệu, sửa giá, khai báo định lượng món.              |
| Preconditions  | Đã đăng nhập đúng quyền.                                         |
| Postconditions | Nguyên liệu, định lượng, giá gợi ý món được cập nhật.            |
| Relationships  | Giá nguyên liệu còn được cập nhật qua UC-KHO-04.                 |
| Rules          | BR03, BR04, BR05                                                 |

**Luồng chính**

1. Quản lý nhập nguyên liệu: tên, đơn vị chuẩn, giá hiện hành/đơn vị (VNĐ nguyên).
2. Quản lý chọn món, thêm dòng định lượng: nguyên liệu, lượng cho một bàn ăn chuẩn 10 người.
3. Hệ thống tính chi phí ước tính = Σ(lượng × giá hiện hành) và giá gợi ý = chi phí / food cost mục tiêu, làm tròn theo TS26; không làm tròn chi phí trước khi chia.
4. Hệ thống lưu định lượng, hiển thị giá gợi ý so với giá bán hiện tại.

**Luồng thay thế**

- 1a. Sửa giá nguyên liệu trực tiếp: hệ thống lưu giá mới, liệt kê món bị ảnh hưởng kèm giá gợi ý mới; quản lý chuyển UC-DM-01 nếu muốn đổi giá bán.
- 1b. Ngưng nguyên liệu: không dùng cho định lượng mới, giữ lịch sử.

**Ngoại lệ**

- 1e. Giá âm, thiếu đơn vị: không lưu.
- 1f. Đổi đơn vị chuẩn của nguyên liệu đã tạo: không cho đổi; cần đơn vị khác thì tạo nguyên liệu mới (giữ đúng nghĩa lượng trong định lượng, phiếu nhập và kiểm kê đã có).
- 2e. Lượng không dương hoặc nguyên liệu trùng trong cùng món: yêu cầu sửa.

## UC-DM-04: Manage services {#uc-dm-04}

| Field          | Content                                                                       |
| -------------- | ----------------------------------------------------------------------------- |
| Name           | Manage services                                                               |
| Tên tiếng Việt | Quản lý dịch vụ                                                               |
| Actor          | Branch manager                                                                |
| Goal           | Duy trì dịch vụ kèm theo (dọn dẹp, karaoke, trang trí cổng...) để khách chọn. |
| Trigger        | Thêm/sửa/ngưng dịch vụ.                                                       |
| Preconditions  | Đã đăng nhập đúng quyền.                                                      |
| Postconditions | Dịch vụ dùng cho tạm tính/đơn mới.                                            |
| Relationships  | —                                                                             |
| Rules          | BR04                                                                          |

**Luồng chính**

1. Quản lý nhập tên, mô tả, đơn vị tính, đơn giá.
2. Hệ thống kiểm tra, lưu dịch vụ đang cung cấp.

**Luồng thay thế**

- 1a. Sửa đơn giá: chỉ áp dụng đơn mới; hợp đồng đã chốt giữ giá cũ.
- 1b. Ngưng dịch vụ: ẩn khỏi đơn mới.

**Ngoại lệ**

- 2e. Thiếu tên hoặc đơn giá âm: không lưu.

## UC-DM-05: Manage equipment catalog {#uc-dm-05}

| Field          | Content                                                                           |
| -------------- | --------------------------------------------------------------------------------- |
| Name           | Manage equipment catalog                                                          |
| Tên tiếng Việt | Quản lý danh mục dụng cụ                                                          |
| Actor          | Branch manager, Storekeeper                                                       |
| Goal           | Có định mức, tồn tối thiểu, dự trù, giá bồi thường để tính nhu cầu và bồi thường. |
| Trigger        | Thêm/sửa/ngưng loại dụng cụ.                                                      |
| Preconditions  | Đã đăng nhập đúng quyền.                                                          |
| Postconditions | Loại dụng cụ dùng cho tính nhu cầu, xuất, thu hồi.                                |
| Relationships  | Lượng tồn tăng qua UC-KHO-05, không nhập ở đây.                                   |
| Rules          | BR13                                                                              |

**Luồng chính**

1. Thủ kho nhập tên, đơn vị, cơ sở định mức (theo người / bàn bố trí / bữa), định mức.
2. Thủ kho nhập tồn tối thiểu, dự trù % (bỏ trống dùng TS04, mặc định 10%; nhập 0 nếu không dự trù).
3. Quản lý cơ sở nhập/duyệt giá bồi thường.
4. Hệ thống kiểm tra, lưu.

**Luồng thay thế**

- 1a. Đồ cồng kềnh (rạp, loa...): không định mức, lượng nhập trực tiếp theo bữa.
- 1b. Ngưng loại dụng cụ: không dùng cho bữa mới.

**Ngoại lệ**

- 3e. Thủ kho sửa giá bồi thường: không có quyền.
- 4e. Định mức, dự trù, tồn tối thiểu hoặc giá âm: không lưu.

## UC-DM-07: Manage business settings {#uc-dm-07}

| Field          | Content                                                                                                     |
| -------------- | ----------------------------------------------------------------------------------------------------------- |
| Name           | Manage business settings                                                                                    |
| Tên tiếng Việt | Quản lý tham số nghiệp vụ                                                                                   |
| Actor          | Branch manager                                                                                              |
| Goal           | Điều chỉnh tham số cho dữ liệu mới, không đổi cam kết đã chốt.                                              |
| Trigger        | Cần đổi tỷ lệ/mốc.                                                                                          |
| Preconditions  | Đã đăng nhập đúng quyền.                                                                                    |
| Postconditions | Tham số mới áp dụng từ thời điểm lưu.                                                                       |
| Relationships  | —                                                                                                           |
| Rules          | BR04, BR06, BR07, BR08, BR09, BR10, BR12. Danh sách ngày lễ cố định; chỉ sửa tỷ lệ phụ thu TS28–TS29 ở đây. |

**Luồng chính**

1. Hệ thống hiển thị danh mục tham số nghiệp vụ toàn hệ thống kèm giá trị hiện hành:
   - _Tài chính & Giá_: Food cost mục tiêu (mặc định 35%), Thuế suất VAT theo cấu hình (local khởi tạo 0 nếu chưa cấu hình hoặc lưu tham số; không khẳng định mức thuế pháp định), Tỷ lệ cọc tối thiểu/tối đa (TS02 = 50%, TS03 = 100%), Đơn vị làm tròn tiền (TS26 = 500 VNĐ), Tỷ lệ phụ thu lễ thường (TS28 = 10%) và Tết (TS29 = 20%). Hai tỷ lệ không âm, tính trên tiền món trước thuế theo BR04; không sửa danh sách ngày.
   - _Quy mô & Thực đơn_: Ngưỡng khuyến nghị số món tự chọn (TS01 = 6), Số bàn tối thiểu (TS10 = 1). Bàn chuẩn 10 suất là cơ sở tính giá và định lượng, không phải ngưỡng số người nhập vào.
   - _Thời gian & Giữ chỗ_: Số ngày đặt trước [3, 90] ngày (TS08, TS09), Thời hạn giữ chỗ tạm (TS06 = 24h), Hiệu lực QR (TS07 = 15 phút), Hiệu lực snapshot giá (TS05 = 7 ngày).
   - _Điều chỉnh & Hủy_: Mốc đổi món (TS11 = 5 ngày), Mốc đổi bàn (TS12 = 3 ngày), Tỷ lệ giảm bàn tối đa (TS13 = 15%), Bảng bậc hoàn cọc (TS14: $\ge 30$ ngày 100%, 15–<30 ngày 50%, <15 ngày 0%).
   - _Vận hành & Tài nguyên_: Bán kính phục vụ tham khảo chỉ hiển thị (TS17 = 20 km), Bán kính miễn phí vận chuyển (TS15 = 10 km, phụ phí TS16 = 15.000 đ/km vượt), Tỷ lệ dự trù dụng cụ (TS04 = 10%), Ngưỡng hao hụt miễn bồi thường (TS25 = 1%), Giờ có mặt trước tiệc (TS18 = 3h), Giờ cách ly vệ sinh dụng cụ (TS19 = 12h), Giờ làm tối đa/ngày (TS20 = 12h), Nghỉ giữa ca (TS21 = 8h), Định mức phục vụ (TS22: $\lceil \text{bàn bố trí}/3 \rceil$), Định mức bếp (TS23: $\max(2, \lceil \text{bàn ăn}/5 \rceil)$), Định mức vận chuyển (TS24: 2 người / 10 bàn có rạp), Số lần sai mật khẩu trước khi khóa (TS27 = 5 lần).
2. Quản lý sửa giá trị mong muốn.
3. Hệ thống kiểm tra miền giá trị hợp lệ, lưu giá trị mới kèm người sửa và thời điểm áp dụng; không thay đổi các hợp đồng và cam kết đã chốt trước thời điểm lưu.

**Luồng thay thế**

- 2a. Sau chốt kỳ food cost: hệ thống gợi ý dùng food cost thực tế làm mục tiêu; quản lý chấp nhận hoặc giữ.

**Ngoại lệ**

- 3e. Giá trị ngoài miền của tham số, số âm hoặc mốc thời gian không hợp lệ: từ chối lưu. Food cost mục tiêu phải dương; thuế suất, dự trù và ngưỡng miễn bồi thường được phép bằng 0; cọc tối thiểu không vượt cọc tối đa; ngày đặt trước tối thiểu không vượt tối đa.

**Food-cost target acceptance**

- Quản lý chủ động chấp nhận actual food cost dương của kỳ đã chốt; hiệu lực ngay khi lưu.
- Lưu kỳ và phiên bản chốt nguồn, giá trị, người chấp nhận và thời điểm; không thay đổi các tham số khác hoặc bản hợp đồng đã phát hành.
- Nguồn bị mở lại làm provenance lỗi thời, không hoàn tác mục tiêu đang áp dụng. Cần thao tác mới để thay đổi mục tiêu.
- HTTP: `POST /api/v1/business-settings/food-cost-acceptances/{month}` với `Idempotency-Key`; đọc provenance bằng `GET /api/v1/business-settings/food-cost-acceptances/{id}`. Cả hai chỉ dành cho quản lý.
