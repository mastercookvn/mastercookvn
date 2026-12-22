# Backend Completion Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Hoàn thiện toàn bộ backend local theo 38 use case, không nhầm code tồn tại với hành vi đã được kiểm chứng.

**Architecture:** Giữ feature-based monolith và HTTP contract hiện có, trừ thay đổi được ghi rõ tại decision gate. Bàn giao theo workflow; giữ transaction, ownership, snapshot và idempotency tại feature sở hữu. Năm sub-plan dưới đây là các đơn vị giao việc nối tiếp, không phải năm nhánh triển khai độc lập đồng thời.

**Tech Stack:** Java 27, Spring Boot 4.1.2 theo POM, Maven wrapper, PostgreSQL, Flyway, JUnit, existing HTTP/security test support, S3-compatible local storage.

**Spec:** `docs/superpowers/specs/2026-12-17-backend-completion-design.md` — người dùng đã duyệt ngày 2026-12-17; D9 do người dùng giao quyền quyết định.

## Execution Checkpoint

- Thực hiện trực tiếp trên `main`, không subagent hoặc delegated review, theo yêu cầu người dùng.
- A1–A5, B1–B3 và C1–C6 đã hoàn thành; checkpoint C6 ngày 2026-12-20.
- C6 qua 446 unit tests, 176 integration tests không skip (gồm real object-storage smoke),
  14 API-review tests, PMD và formatting.
- AWS SDK S3 và Time4J đã được người dùng cho phép. Ngày 2026-12-20 người dùng yêu cầu tiếp tục
  ba nhóm việc chính: payments/activation (C6–C7), changes/cancellation/refunds (D1–D3),
  staffing/service operations (D4–D5); dừng trước các nhóm sau.
- Người dùng chọn SePay bank-transfer QR cho C7. Cần chốt adapter theo tài liệu chính thức và
  chứng minh Test mode trước khi ghi nhận hoàn thành; không tự quyết định các owner gate còn lại.
- Người dùng cho phép thực hiện local trước khi có cấu hình Test mode; adapter local không
  được tính là hoàn thành C7 hoặc UC-HD-03. Không tự mở tunnel hay công bố callback ra ngoài.
- Local checkpoint C7 ngày 2026-12-20 qua 449 unit tests, 190 integration tests không skip
  (gồm real storage smoke), 14 API-review tests, PMD zero và formatting; actual SePay Test mode
  còn pending. Có thể tiếp tục phần D1 không phụ thuộc provider acceptance theo phạm vi đã duyệt.
- D1 hoàn thành ngày 2026-12-20: 449 unit tests, 209 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; PMD zero, 552 Java files sạch formatting.
  Sau khi người dùng tạm dừng vì giới hạn usage rồi yêu cầu hoàn tất thay đổi hiện tại,
  đã hoàn tất D1 và dừng trước D2; sau đó người dùng yêu cầu tiếp tục.
- D2 hoàn thành ngày 2026-12-20: 451 unit tests, 218 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 567 Java files sạch formatting.
  C7 actual provider acceptance vẫn pending.
- D3 hoàn thành ngày 2026-12-20: 451 unit tests, 226 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 576 Java files sạch formatting.
  Khi đó đóng/mở lại quyết toán vẫn thuộc D6, chưa được triển khai.
- D4 hoàn thành ngày 2026-12-20: 451 unit tests, 239 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 586 Java files sạch formatting.
  Sau đó thực hiện D5: tiến độ phục vụ và workflow dụng cụ.
- D5 hoàn thành ngày 2026-12-20: 451 unit tests, 248 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 594 Java files sạch formatting.
  Đã dừng sau D5; sau đó người dùng yêu cầu tiếp tục D6. C7 actual provider acceptance vẫn pending.
- D6 hoàn thành ngày 2026-12-20: 451 unit tests, 260 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 605 Java files sạch formatting.
  Quyết toán dùng nghĩa vụ hiện hành, giữ audit đóng/mở và trạng thái CANCELLED theo D8 đã duyệt.
  Sau đó người dùng yêu cầu thực hiện task tiếp theo.
- E1 hoàn thành ngày 2026-12-20: 451 unit tests, 269 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 607 Java files sạch formatting.
  Chốt/mở lại kỳ bảo vệ nguồn doanh thu và lưu bản chốt trước trong audit. Khi đó E2–E5 và actual
  SePay Test mode chưa hoàn thành.
- Owner decision D4 đã chốt: quản lý chấp nhận actual food cost có hiệu lực ngay; giữ provenance
  và đánh dấu nguồn lỗi thời khi mở lại, không rollback mục tiêu. Không có scheduler tháng sau.
- E2 hoàn thành ngày 2026-12-20: 451 unit tests, 281 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 612 Java files sạch formatting.
  Chấp nhận target có replay, audit nguồn và quyền quản lý; E3–E5 và actual SePay Test mode còn lại.
- E3 hoàn thành ngày 2026-12-21: 451 unit tests, 290 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 620 Java files sạch formatting.
  Review nội bộ chỉ cho bữa COMPLETED, đúng owner/actor và replay; tiếp theo E4 dashboard/reports.
  E5 và actual SePay Test mode vẫn chưa hoàn thành.
- E4 hoàn thành ngày 2026-12-21: 451 unit tests, 303 integration tests không skip (gồm real
  storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 630 Java files sạch.
  Dashboard theo union quyền, báo cáo tách doanh thu phục vụ khỏi dòng tiền và tổng toàn bộ bộ lọc.
  E5 handoff/hành trình và actual SePay Test mode vẫn còn lại; chưa tuyên bố toàn backend hoàn tất.
- E5 hoàn thành local ngày 2026-12-21: 451 unit tests, 308 integration tests không skip (gồm
  real storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 632 Java files sạch.
  Năm hành trình HTTP dùng bearer thật, không SQL bỏ qua trạng thái nghiệp vụ. Runbook và mapping
  đủ 38 UC tại `backend/LOCAL_ACCEPTANCE.md`; cập nhật trạng thái auth/architecture/AGENTS.
  Chỉ còn actual SePay Test mode acceptance của C7/UC-HD-03 chưa được chứng minh; không tự mở
  tunnel, công bố callback hoặc tuyên bố production-ready. Hoàn tất công việc hiện tại và dừng.

## Global Constraints

**C7 provider checkpoint 2026-12-22:** Owner configured Test mode and authorized callback-only
Tailscale forwarding plus an isolated operator fixture in the dedicated test database. Actual
100,000 VND provider delivery was verified through authenticated payment/contract reads and scoped
ledger checks: one event/receipt, exact allocations, ACTIVE contract, two confirmed meals/holds.
Wrong-key callback returned 401; unrelated public paths returned 404. Provider resend/deduplication
and a separate late-payment scenario remain pending. Do not mark C7 fully complete or commit secrets.

- Phạm vi **local**, không production rollout, OTP, payroll, attendance, PDF/Excel hoặc danh mục loại tiệc.
- Đọc root/backend/docs `AGENTS.md`, business topic tương ứng và domain model trước từng task.
- `docs/src/business/system-parameters.md` là nguồn chuẩn TS01–TS27; D9 bổ sung hai tỷ lệ, không đánh số lại các TS cũ.
- Mặc định: 10 người/bàn; đặt trước 3–90 ngày; dưới 6 món chỉ cảnh báo.
- Tiền dùng `BigDecimal`, VNĐ nguyên; làm tròn **tổng bữa một lần** theo bội 500, half-up, lưu rounding difference.
- Mốc ngày/tháng theo `Asia/Ho_Chi_Minh`, thời gian kiểm soát bằng `Clock`.
- Phí giao = `max(0, km − 10) × 15000`; 20 km chỉ hiển thị, không cảnh báo hoặc chặn.
- Giữ tạm 24 giờ; QR 15 phút; giá/thuế/điều khoản/compensation đã chốt không đổi theo danh mục.
- Phụ thu lễ D9: 10% vào 01/01, 30/04, 01/05, 02/09 dương và 10/03 âm; 20% vào 01–03/01 âm.
  Chỉ trên tiền món trước thuế, ngày bắt đầu bữa theo giờ VN, không stack/nghỉ bù/tháng nhuận.
- `CurrentAccount` là nguồn actor; không tin owner, role, giá, payment status hay capacity do client gửi.
- `ApiAccess.owner` không tự bảo vệ bản ghi: query và command phải enforce owner scope, cùng hợp đồng.
- Giữ nguyên protocol lock account → token family và admin guard → canonical account UUID.
- Không đổi ngưỡng/suppress PMD; không builder hóa constructor dependency để giấu long parameter list.
- Không sửa migration đã áp dụng, reset app DB hoặc chạy PostgreSQL tests trên app DB.
- Giữ shared controllers, explicit operationIds, `api-review` DB-free/localhost và `api` có authorization thật.
- Swagger bằng English không UC/BR/TS IDs; message người dùng bằng Vietnamese; internal metadata giữ traceability.
- Không thêm dependency hoặc dùng API thư viện mới trước khi tra current docs/kiểm tra phiên bản.
- Không tự tạo helper cho mapping/logic nhỏ; builder dùng khi construction phức tạp theo backend rules.
- Không commit generated SVG, secrets hoặc test report artifacts.

## Review Focus

1. **Replay với payload khác:** trả conflict, không tái dùng kết quả của lệnh khác; test ở A3/B3/C2/C5/D2/D3.
2. **Client dùng ID thuộc khách/hợp đồng khác:** không đọc hoặc thay đổi dữ liệu chéo; test ở C2/C6/D1/D3/E3/E4.
3. **Biên ngày VN, âm lịch và ca qua đêm:** tiền, deadline và rest phải theo cùng clock/timezone; test ở B1/C1/D4/E1.
4. **Hai transaction cùng lấy capacity hoặc ghi tiền cuối:** không oversell/double charge; test ở A5/C4/C5/C6/D1/D5.
5. **Thất bại sau side effect và sự kiện đến muộn:** rollback hoặc reconcile quan sát được, không mất tiền/tồn; test ở B3/C7/D5/D6/E1.

---

## Plan Index and Dependencies

| Thứ tự | Sub-plan                                                             | Tasks | Phạm vi | Điều kiện bắt đầu                           |
| ------ | -------------------------------------------------------------------- | ----- | ------- | ------------------------------------------- |
| 1      | [Baseline and existing features](2026-12-17-backend-baseline.md)     | A1–A5 | P0–P1   | Có test DB riêng; không sửa app DB          |
| 2      | [Operational inputs](2026-12-17-backend-operational-inputs.md)       | B1–B3 | P2      | A1–A5 qua                                   |
| 3      | [Booking and activation](2026-12-17-backend-booking-activation.md)   | C1–C7 | P3–P5   | B1–B3 qua; D7 trước C5, D6 trước C7 adapter |
| 4      | [Changes and operations](2026-12-17-backend-changes-operations.md)   | D1–D6 | P6–P7   | C6 qua; các gate được chỉ rõ ở task         |
| 5      | [Inventory and reporting](2026-12-17-backend-inventory-reporting.md) | E1–E5 | P8–P9   | D5/D6 cho dữ liệu thật; D4 trước E2         |

Tổng cộng **26 task**. C7 provider có thể bị chặn trong khi manual workflow tiếp tục.
Không nghiệm thu “toàn bộ backend” khi C7 hoặc bất kỳ task bắt buộc nào còn chưa hoàn thành.
Mỗi task kết thúc bằng review gate; không chờ cuối roadmap mới review.

## Decision Register

| Decision                                                    | Trạng thái                                                                                              | Task bị chặn                         |
| ----------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- | ------------------------------------ |
| D1 no-deposit immediate vs confirmation                     | Đã chốt 2026-12-20: một lệnh hủy ngay, không staff approval                                             | D2 cập nhật business contract        |
| D2 cancellation preview lifetime/recalculation              | Đã chốt 2026-12-20: 15 phút; tài chính đổi cần preview/version mới; hết hạn tạo request/time mới        | D2 cập nhật business contract        |
| D3 partial withdrawal pending order                         | Đã chốt 2026-12-20: chỉ rút toàn đơn PENDING chưa contract                                              | D2 cập nhật business contract        |
| D4 actual food-cost target effective time/source reopen     | Đã chốt: áp dụng ngay; nguồn mở lại thành outdated, không rollback target                               | E2                                   |
| D5 replacement of cancelled equipment draft                 | Đã chốt 2026-12-20: cùng issue identity, lưu cancelled revision và audit draft revision mới             | D5 cập nhật business contract        |
| D6 payment provider, sandbox and verified notification      | SePay bank-transfer QR đã chọn 2026-12-20; adapter local có contract, còn actual Test-mode verification | C7 provider acceptance               |
| D7 atomic acceptance/issuance HTTP contract and terms input | Đã chốt 2026-12-19: acceptance nhận terms/surcharges; contract route là adapter cùng atomic command     | C5                                   |
| D8 terminal contract state after all meals cancelled        | Owner: giữ CANCELLED nếu mọi bữa hủy; có bữa phục vụ thì COMPLETED khi chốt đủ                          | D6 terminal aggregation              |
| D9 holiday policy                                           | Đã chốt theo delegation                                                                                 | B1/C1 triển khai policy trong design |

Chấp thuận thiết kế không tự chốt D1–D8. Mỗi gated task mở đầu bằng việc nhận quyết định,
cập nhật business docs và test contract. Nếu chưa có quyết định thì **STOP task đó**;
không ghi một implementation phỏng đoán vào main branch.

## File and Interface Conventions

- `M/` = `backend/src/main/java/mastercookvn/mastercookvn/`.
- `T/` = `backend/src/test/java/mastercookvn/mastercookvn/`.
- `R/` = `backend/src/main/resources/`.
- Các path dùng ba prefix trên đều mở rộng chính xác; không có package root thứ hai.
- Các signature trong sub-plan là service boundary, không phải yêu cầu gọi một transactional
  service từ chính instance của nó. Internal command collaborator có tên theo trách nhiệm.
- Signature list/query trước A4 có nhiều tham số. A4 chuyển sang feature-owned filter record
  cộng `PageQuery`; giữ nguyên HTTP query names và cập nhật các sub-plan bằng signature thực tế.
  Không giữ signature cũ vi phạm PMD chỉ vì nó được trích trong audit.
- Migration mới được cấp version sau khi A1 xác định history và khi task thật sự chạy:
  chọn version nguyên chưa dùng lớn hơn mọi version đang có trong branch/history,
  kiểm tra lại trước commit. Suffix trách nhiệm nằm trong task; không dành sẵn V11/V12
  vì repo có thể có migration khác khi đến pha sau.
- Các file mới được nêu là trách nhiệm cần có; chỉ tách thêm policy/query khi logic thực sự
  cần và cập nhật file map tại review. Không tạo hàng loạt empty interfaces/entities.

## Execution and Verification Protocol

1. Bắt đầu từng task bằng status/diff; không overwrite thay đổi không thuộc task.
2. Đọc test hiện có và giữ evidence còn hợp lệ. Với thay đổi hành vi: test trước, chứng minh đỏ,
   viết code nhỏ nhất, chứng minh xanh; test chỉ framework/accessor không bắt buộc.
3. DB test dùng fixture riêng. Test race phải có ít nhất hai transaction/kết nối độc lập,
   synchronization xác định và kết quả commit quan sát được; không dùng sleep để suy diễn.
4. HTTP business IT bật `api` cùng cấu hình test DB, test JWT/rate secrets riêng,
   không bật `api-review` để bỏ authorization. Override active profiles rõ ràng vì Maven
   `integration-test` mặc định chỉ đặt Spring profile `integration-test`.
5. Khi thêm test, focused commands trong sub-plan chỉ chọn test đó; full gate không thay thế bằng focused test.
6. Không chạy Maven song song vào cùng `backend/target`.
7. Trước commit Java: `just backend-format`, focused tests, `just backend-check`;
   persistence thêm integration gate; contract thêm API-review gate.
   Trong A1–A4 còn baseline lỗi, lưu rõ remaining failures; không gọi full gate xanh
   và chỉ checkpoint khi đã review, không suppress để commit.
8. Commit nhỏ theo conventional scopes `backend`, `docs`, `repo` được phép.
   Stage đúng files của task, không `git add .`.

### Commands

```sh
# Unit/slice test: thay <TestName> bằng tên test task định nghĩa.
./mvnw -B -ntp -pl backend -am -Dtest=<TestName> -Dsurefire.failIfNoSpecifiedTests=false test

# PostgreSQL/full API test: thay <ITName>, không bỏ regular tests mặc định.
./mvnw -B -ntp -pl backend -am -Pintegration-test -Dit.test=<ITName> verify

# Gates đóng sub-plan / toàn bộ.
just backend-check
./mvnw -B -ntp -pl backend -am -Papi-review verify
./mvnw -B -ntp -pl backend -am -Pintegration-test verify
```

Output đạt: selected test thực sự chạy, 0 failures/errors; `verify` phải `BUILD SUCCESS`,
không chỉ test pass trước khi PMD/Spotless fail.
Test DB: mặc định `localhost:5432/mastercookvn_test`, hoặc database riêng từ
`backend/compose.yaml` ở `127.0.0.1:5433` với `TEST_DATABASE_URL` tương ứng.
Không tự khởi động hoặc clean database khi chưa kiểm tra quyền sở hữu và scope.

## Coverage and Self-review

| UC                                               | Task đóng acceptance        |
| ------------------------------------------------ | --------------------------- |
| UC-TK-01, UC-TK-02, UC-TK-03                     | A2/A5                       |
| UC-DM-01, UC-DM-02, UC-DM-03, UC-DM-04, UC-DM-05 | A3/A5; attachment B3        |
| UC-DM-07                                         | B1; food-cost acceptance E2 |
| UC-DT-01                                         | C1                          |
| UC-DT-02, UC-DT-06                               | C2, C6                      |
| UC-DT-03                                         | C3                          |
| UC-DT-04                                         | C4                          |
| UC-DT-05, UC-HD-01                               | C5                          |
| UC-HD-02, UC-HD-04                               | C6                          |
| UC-HD-03                                         | C7                          |
| UC-HD-05                                         | D1                          |
| UC-HD-06                                         | D2                          |
| UC-HD-07                                         | D3                          |
| UC-HD-08                                         | D6                          |
| UC-NS-01                                         | B2                          |
| UC-NS-02                                         | D4                          |
| UC-VH-01                                         | D5                          |
| UC-KHO-01, UC-KHO-02, UC-KHO-03, UC-KHO-04       | A5/E1; target E2            |
| UC-KHO-05, UC-KHO-08                             | A3/A5; real workflow D5     |
| UC-KHO-06, UC-KHO-07                             | D5                          |
| UC-CS-01                                         | E3                          |
| UC-BC-01, UC-BC-02, UC-BC-03                     | E4                          |

- [x] Spec coverage: đủ 38 UC; UC-DM-06 đã bỏ, không tạo lại.
- [x] Supporting attachment, schema, authorization, late-funds và handoff có task.
- [x] Interfaces dùng existing DTOs; signature thay đổi chỉ qua A4/D7 gate và cập nhật người dùng interface.
- [x] Mỗi task có failing evidence, implementation responsibility, verification và commit.
- [x] Năm review risks có owning tests, không chỉ ghi ở checklist.
- [x] Không biến open decision thành rule đã duyệt; không ước lượng thời gian thiếu căn cứ.
- [x] Người dùng chọn tự triển khai trong session, không dùng subagent, và cho phép làm trong checkout `main`.

Kết quả audit trước khi viết plan: 301 regular và 12 API-review tests qua; `verify` thất bại
với 53 PMD violations, Spotless báo 24 file, PostgreSQL chưa kiểm chứng.
Đây là baseline lịch sử, không phải bằng chứng task trong plan đã hoàn thành.
