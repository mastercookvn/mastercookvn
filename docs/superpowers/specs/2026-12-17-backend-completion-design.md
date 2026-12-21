# Backend Completion Design

## Status and Scope

- Ngày kiểm tra: 2026-12-17.
- Trạng thái: người dùng đã duyệt thiết kế, sau đó đổi sang tự triển khai trong session,
  không dùng subagent; cho phép làm trong checkout `main` hiện tại. Các decision gate D1–D8 vẫn giữ nguyên.
- Yêu cầu: kiểm tra toàn bộ phần còn lại của `backend/` và chuẩn bị lộ trình hoàn thiện.
- Phạm vi đã trao đổi: hoàn thiện nghiệp vụ chạy **local**, không phải production readiness.
- Hướng đã chọn: **workflow-first**, bàn giao từng luồng nghiệp vụ có kiểm chứng thay vì hoàn thiện CRUD từng bảng.
- Tài liệu này là thiết kế tổng thể và danh sách công việc còn lại. Kế hoạch triển khai chi tiết sẽ viết sau khi được duyệt.

### Audit Checklist

- [x] Đối chiếu đặc tả, bảng tham số, toàn bộ use case và các bất biến domain liên quan.
- [x] Phân loại service có triển khai, service stub và stub chủ đích của `api-review`.
- [x] Chạy kiểm tra hiện trạng không thay đổi source nghiệp vụ.
- [x] Xác định thứ tự phụ thuộc, điều kiện nghiệm thu và quyết định chưa chốt.
- [x] Hoàn tất builder check và cập nhật thiết kế; D9 đã chốt theo quyền quyết định người dùng giao.
- [x] Người dùng duyệt thiết kế trước khi viết kế hoạch triển khai chi tiết.

## Intent

Backend phải hỗ trợ trọn vòng đời: cấu hình và danh mục → tạm tính và gửi đơn → khảo sát
và kiểm tra tài nguyên → nhận đơn/phát hành hợp đồng → xác nhận và cọc → điều chỉnh,
hủy hoặc phục vụ → thu hồi dụng cụ → quyết toán → kiểm kê và báo cáo.

Không xem một endpoint có Swagger, entity hoặc repository là đã hoàn thành nghiệp vụ.
Các phần đã có code được giữ lại và kiểm chứng, không viết lại mặc định.

### Goals

1. Bao phủ đủ 38 use case đang có trong đặc tả và các khả năng hỗ trợ bắt buộc.
2. Không còn `501` trong luồng `api` đã nghiệm thu; giữ `501` chủ đích của `api-review`.
3. Bảo toàn tiền, tài nguyên, lịch sử, phân quyền và tính nguyên tử khi có thao tác đồng thời.
4. Có hướng dẫn local và bộ bằng chứng chạy lại được, không phụ thuộc dữ liệu cá nhân.
5. Phân biệt rõ đã triển khai, đã kiểm chứng, chưa triển khai và bị chặn bởi quyết định.

### Non-goals and Anti-goals

- Không mở rộng sang triển khai production, HA, cloud infrastructure, SSO hoặc OTP.
- Không thêm payroll, attendance, nhà cung cấp dịch vụ ngoài, xuất PDF/Excel hay danh mục loại tiệc.
- Không tạo nghiệp vụ xuất nguyên liệu theo từng bữa.
- Không giả lập thanh toán thành công rồi gọi đó là tích hợp đối tác thật.
- Không giảm ngưỡng PMD, bỏ kiểm tra hoặc gom dependency vào wrapper vô nghĩa để làm xanh build.
- Không reset database đang dùng, sửa migration đã áp dụng hoặc commit generated SVG.

## Sources and Audit Limits

Nguồn chuẩn: `docs/src/specification.md`, `docs/src/business/system-parameters.md`,
`docs/src/business/use-case-catalog.md`, sáu topic `docs/src/business/*/use-case.md`,
và các ràng buộc trong `docs/src/models/domain-model.md`.

Ràng buộc kỹ thuật: `backend/AGENTS.md`, `backend/ARCHITECTURE.md`,
`backend/AUTHENTICATION.md`, `backend/pom.xml` và cấu hình hiện có.

Đã kiểm tra bề mặt service, DTO/controller liên quan, migration, cấu hình, test hiện có
và các điểm nối giữa module. Đây là audit mức thiết kế và mức độ hoàn thiện,
không phải chứng nhận đúng đắn từng dòng của toàn bộ backend.
Chưa chạy PostgreSQL integration suite, object-storage smoke test hoặc payment sandbox.

## Approaches

| Hướng                            | Lợi ích                                                                             | Đánh đổi                                                                       |
| -------------------------------- | ----------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| **Workflow-first — đã chọn**     | Mỗi mốc chứng minh được một phần hành trình thực tế; phát hiện sớm lỗi xuyên module | Phải xử lý dependency và transaction boundary trước CRUD tiện lợi              |
| Module-first                     | Dễ giao việc theo package và kiểm đếm endpoint                                      | Dễ tạo nhiều module “xong” nhưng không chạy được nhận đơn, cọc hoặc quyết toán |
| Chỉ đóng baseline kỹ thuật trước | Phạm vi nhỏ, nhanh có build ổn định                                                 | Không đáp ứng yêu cầu lập lộ trình toàn bộ phần nghiệp vụ còn thiếu            |

Baseline kỹ thuật vẫn là pha đầu của hướng đã chọn, không thay thế phần nghiệp vụ.
Không đổi stack hoặc cấu trúc feature-based monolith.

## Observed Baseline

### Verification Results

Các lệnh dưới đây đã chạy từ root, không áp dụng formatter và không sửa source:

| Lệnh                                                 | Kết quả quan sát                                                                                    |
| ---------------------------------------------------- | --------------------------------------------------------------------------------------------------- |
| `./mvnw -B -ntp -pl backend -am verify`              | 301 regular tests: 0 failure/error/skip; build thất bại ở PMD với 53 violations                     |
| `./mvnw -B -ntp -pl backend -am -Papi-review verify` | 301 regular tests và 12 `ApiReviewContractIT` tests: 0 failure/error/skip; build vẫn thất bại ở PMD |
| `./mvnw -B -ntp -pl backend spotless:check`          | Thất bại: 24 file cần định dạng                                                                     |

`backend/target/pmd.xml`, `backend/target/surefire-reports/` và
`backend/target/failsafe-reports/` là artifact local, không commit.
Không diễn giải test qua là toàn bộ `verify` qua. DB-free contract test không chứng minh
migration, transaction, ownership, locking hoặc dữ liệu bền vững trên PostgreSQL.

### Immediate Findings

1. Có hai migration cùng version: `V8__inventory_workflow.sql` và
   `V8__remember_manager_assignment.sql`. Chưa đọc lịch sử migration của database đang dùng.
   Phải xử lý trước DB acceptance; không chọn tên/version thay thế khi chưa biết lịch sử đã áp dụng.
2. Authentication/account, catalog, equipment và inventory đã có implementation;
   mức chứng minh bằng database còn thiếu.
3. `ApiAccess.owner` là metadata, không tự lọc quyền sở hữu bản ghi.
   Service/query phải thực thi owner scope và quan hệ cùng hợp đồng.
4. `CatalogService` hiện không có review implementation tách biệt như account/equipment/inventory.
   Cần giữ khả năng DB-free và lỗi `501` có kiểm soát khi hoàn thiện profile.
5. `backend/README.md` còn mô tả các business service đều là stub, không khớp code hiện tại.
   Các ghi chú trạng thái trong architecture/authentication phải cập nhật theo bằng chứng thực tế.
6. Root `compose.yaml` chưa publish port của RustFS; backend chạy trên host chưa có đường
   endpoint local được tài liệu hóa. `application.properties` mới có public URL base,
   chưa đủ cấu hình upload endpoint/bucket/credential.
7. Có endpoint nhận đơn và endpoint phát hành hợp đồng riêng; nhận đơn không nhận payload
   điều khoản. Phải hòa giải với yêu cầu nhận đơn và phát hành hợp đồng cùng thao tác trước pha P4.
8. Model/DTO hiện có chưa tự chứng minh đủ snapshot, content version, idempotency payload,
   cancellation request hoặc online payment request bền vững. Pha tương ứng phải đánh giá
   và bổ sung persistence tối thiểu cần thiết, không chỉ lấp body service.

### Real Service Stubs

Không tính `Review*Operations`, vì đây là stub chủ đích cho review API không database.

| File trong `backend/src/main/java/mastercookvn/mastercookvn/` | Số method stub | Khả năng còn thiếu                                                                |
| ------------------------------------------------------------- | -------------: | --------------------------------------------------------------------------------- |
| `booking/BookingService.java`                                 |             12 | Tạm tính, đặt online/đặt hộ, truy vấn, khảo sát, kế hoạch, khả dụng, nhận/từ chối |
| `contracts/ContractService.java`                              |             19 | Hợp đồng, xác nhận online/giấy, phụ lục, hủy/no-show, quyết toán/đóng             |
| `payments/PaymentService.java`                                |              7 | Lịch sử, yêu cầu online, trạng thái/callback, thu tay, hoàn, công nợ hoàn         |
| `staffing/StaffingService.java`                               |              9 | Hồ sơ, phân công, sửa/xóa phân công, tiến độ                                      |
| `reporting/ReportingService.java`                             |              9 | Dashboard, báo cáo, đánh giá                                                      |
| `settings/SettingsService.java`                               |              3 | Chính sách công khai, đọc và cập nhật tham số                                     |
| `attachments/AttachmentService.java`                          |              2 | Upload và đọc metadata                                                            |
| **Tổng**                                                      |         **61** | Không phải số use case hoặc số endpoint                                           |

## Use-case Coverage

**I/U**: có implementation, còn cần DB acceptance và kiểm chứng xuyên luồng.
**P**: có một phần hỗ trợ nhưng luồng chính còn stub.
**S**: service chính còn stub. Không hàng nào dưới đây được coi là hoàn thành toàn bộ.
Pha là nơi đóng acceptance, có thể chuẩn bị dependency sớm hơn.

| Use case                        | Trạng thái | Việc còn lại chính                                                   | Pha   |
| ------------------------------- | ---------- | -------------------------------------------------------------------- | ----- |
| UC-TK-01 đăng ký                | I/U        | Liên kết hồ sơ canonical phone/name, unique race và rollback trên DB | P1    |
| UC-TK-02 phiên/mật khẩu         | I/U        | Refresh replay, TS27, thu hồi phiên, cleanup và durable effects      | P1    |
| UC-TK-03 quản trị quyền         | I/U        | Bootstrap, last-active-manager race, quyền mới sau cập nhật          | P1    |
| UC-DM-01 món/loại               | I/U        | Active cascade, giá và ảnh, không sửa snapshot lịch sử               | P1–P2 |
| UC-DM-02 set                    | I/U        | Tổng giá món, ngưng tự động, cạnh tranh cập nhật                     | P1    |
| UC-DM-03 nguyên liệu/định lượng | I/U        | Đơn vị bất biến, recipe pricing và thay giá không tự đổi giá bán     | P1–P2 |
| UC-DM-04 dịch vụ                | I/U        | Quyền, active scope, giữ lịch sử                                     | P1    |
| UC-DM-05 dụng cụ                | I/U        | Tách quyền sửa giá bồi thường, kiểm tra tồn/định mức                 | P1    |
| UC-DM-07 tham số                | P          | Đọc/ghi toàn bộ TS, miền giá trị, audit/effective time               | P2    |
| UC-DT-01 duyệt/tạm tính         | P          | Ghép catalog với server pricing, validation và warnings              | P3    |
| UC-DT-02 gửi đơn                | S          | Một/nhiều bữa, đặt hộ, identity conflict, transaction                | P3    |
| UC-DT-03 khảo sát               | S          | Khảo sát riêng từng bữa và khóa sửa sau nhận                         | P3    |
| UC-DT-04 khả dụng               | S          | Toàn đơn, intra-order overlaps, staff/equipment, expired holds       | P4    |
| UC-DT-05 nhận/từ chối           | S          | Nhận+phát hành+giữ tạm nguyên tử; từ chối có lý do                   | P4    |
| UC-DT-06 lịch sử                | S          | Owner/role-scoped order, meal, contract và payment queries           | P3–P5 |
| UC-HD-01 phát hành              | S          | Snapshot đầy đủ, version, thời hạn và phối hợp nhận đơn              | P4    |
| UC-HD-02 xác nhận               | S          | Online/giấy, nội dung đúng version, kích hoạt khi đủ cọc             | P5    |
| UC-HD-03 thanh toán online      | S          | Provider contract, QR request, callback xác thực và late funds       | P5    |
| UC-HD-04 thu tay                | S          | Phân bổ đúng tổng/cùng hợp đồng, audit/chứng từ                      | P5    |
| UC-HD-05 phụ lục                | S          | Hạn đổi, original baseline, extra deposit và atomic apply            | P6    |
| UC-HD-06 hủy/no-show            | S          | Quyết định D1–D3, tính từng bữa, giải phóng đúng tài nguyên          | P6    |
| UC-HD-07 hoàn tiền              | S          | Nghĩa vụ hoàn còn lại, allocation, evidence và idempotency           | P6    |
| UC-HD-08 quyết toán             | S          | Công thức số dư, equipment prerequisite, đóng/reopen đúng trạng thái | P7    |
| UC-NS-01 hồ sơ nhân sự          | S          | Hồ sơ độc lập account, vị trí chuyên môn và active state             | P2    |
| UC-NS-02 phân công              | S          | Time windows, overlap, giờ/ngày, rest và role                        | P7    |
| UC-VH-01 tiến độ                | S          | State transitions hợp lệ, actor/time, tác động count/settlement      | P7    |
| UC-KHO-01 nhập nguyên liệu      | I/U        | DB idempotency/codes, sửa phiếu, khóa kỳ và invalidation             | P1/P8 |
| UC-KHO-02 kiểm kê               | I/U        | Kỳ tuần tự, tồn hợp lệ, submit và trả nháp                           | P1/P8 |
| UC-KHO-03 chốt kỳ               | P          | Served revenue, close/reopen races, food-cost suggestion D4          | P8    |
| UC-KHO-04 đề xuất giá           | I/U        | Scheduled/catch-up một batch, trọng số, decisions và concurrency     | P1/P8 |
| UC-KHO-05 mua dụng cụ           | I/U        | Tồn sở hữu/sẵn sàng, atomic replay và chứng từ                       | P1/P7 |
| UC-KHO-06 xuất dụng cụ          | P          | Nối với giữ thật từ đơn, chống oversell, quyết định D5               | P7    |
| UC-KHO-07 thu hồi/đếm           | P          | Nối tiến độ/hủy/quyết toán, conservation và cleaning window          | P7    |
| UC-KHO-08 xử lý hư              | I/U        | Chỉ đổi tồn qua action, concurrency và lịch sử                       | P1/P7 |
| UC-CS-01 đánh giá               | S          | Một đánh giá/bữa COMPLETED, đúng người đặt và actor nhập             | P9    |
| UC-BC-01 dashboard              | S          | Alerts theo quyền, nguồn đọc thật và không lộ block khác quyền       | P9    |
| UC-BC-02 tài chính              | S          | Revenue khác cash, food cost kỳ chốt, thống kê đơn và margin         | P9    |
| UC-BC-03 dụng cụ                | S          | Stock, hư/mất, compensation và retained-history aggregates           | P9    |

UC-DM-06 đã bỏ theo đặc tả; không tạo endpoint hoặc danh mục thay thế.
Attachment không có UC riêng nhưng là dependency của ảnh, ký giấy và chứng từ.

## Workflow Architecture

Giữ controller mỏng, HTTP DTO tách entity, xử lý nghiệp vụ theo feature.
Tách policy, command/query hoặc collaborator chỉ khi có trách nhiệm thực sự, không tạo lớp bọc
cho mapping hoặc điều kiện nhỏ. Các tên helper mới là quyết định của builder.

### Shared Invariants

- Tiền dùng `BigDecimal`, VNĐ nguyên; làm tròn cuối bữa theo TS26, lưu riêng chênh lệch.
- Thời điểm lấy từ clock; ranh giới ngày/tháng nghiệp vụ theo `Asia/Ho_Chi_Minh`.
- Thực thi union roles và owner scope tại query/service, không tin ID/quyền/giá do khách gửi.
- Không liên kết chéo hợp đồng giữa bữa, phụ lục, phân bổ, quyết toán và tài nguyên.
- Dữ liệu đã phát hành/xác nhận và giao dịch thành công không sửa đè.
- Mỗi lệnh nhiều bảng có transaction boundary rõ ràng; side effect không lặp khi retry.
- Chọn và tài liệu hóa lock order chung cho order/contract, meal và resource.
  Kiểm tra capacity và ghi hold phải cùng transaction; test đồng thời trên kết nối độc lập.
  Quyết định bổ sung của người dùng ngày 2026-12-19: hư/mất thực tế vẫn phải ghi nhận dù làm
  cam kết cũ thiếu nguồn lực; giữ nguyên holds, hiển thị shortage và chặn giữ mới vượt năng lực,
  không tự hủy cam kết hoặc từ chối số liệu kiểm kê đúng.
- Với endpoint có `Idempotency-Key`: xác định actor/scope, payload equivalence, concurrent replay
  và lỗi key reuse; không chỉ kiểm tra key trước insert mà bỏ qua race.
- Không giữ nguyên liệu theo từng bữa; equipment reservation không phải physical stock.
- Cleanup theo lịch chỉ hỗ trợ; tính đúng đắn của hết hạn không phụ thuộc job đã chạy.

### Critical Transaction Boundaries

1. **Accept + issue:** khóa và đánh giá toàn đơn, giữ capacity cho mọi bữa, chốt snapshot,
   phát hành một contract và đổi trạng thái cùng commit; bất kỳ bữa thiếu tài nguyên đều rollback.
2. **Confirm / receive payment:** cả hai thứ tự đều dẫn đến cùng kết quả; chỉ active khi
   xác nhận đúng version và đủ cọc; hết hạn phải kiểm tra trong transaction.
3. **Addendum apply:** kiểm tra version hiện hành, đủ xác nhận/cọc và capacity mới;
   cập nhật bữa, giữ tài nguyên và nghĩa vụ tiền cùng commit, giữ nguyên bản gốc.
4. **Cancellation:** tính nghĩa vụ từng bữa tại căn cứ đã chốt, hủy phân công,
   nhả giữ chưa xuất; đồ đã xuất vẫn phải đếm và giữ cleaning window.
5. **Count / settle:** chỉ một lần thay đổi stock và compensation; settlement dẫn xuất
   từ giao dịch thành công và nghĩa vụ đúng loại bữa, không tính cọc hai lần.
6. **Close / reopen month:** khóa theo thứ tự tháng, không đóng dựa vào dữ liệu đang thay đổi;
   reopen chỉ kỳ đóng gần nhất, vô hiệu hóa kỳ nháp phụ thuộc và có audit.

## Delivery Phases

Đây là thứ tự bàn giao, không phải cam kết thời gian. Không nên gộp thành một lần triển khai lớn.
Mỗi pha dùng vòng test trước → triển khai → review → verification phù hợp trước khi đóng.
P0 là ưu tiên chặn; P1–P7 là core workflow; P8–P9 vẫn bắt buộc cho phạm vi đầy đủ.

### P0 — Restore the Baseline

**Dependency:** không có. **Phạm vi:** `backend/pom.xml`, PMD report, các file bị báo,
`backend/src/main/resources/db/migration/`, cấu hình test và tài liệu local.

- [ ] Giải quyết 53 PMD violations bằng trách nhiệm nhỏ/cohesive và query objects hợp lý.
- [ ] Định dạng 24 file, không chạy formatter toàn repo làm nhiễu frontend.
- [ ] Kiểm tra migration history trước khi hòa giải hai V8; bảo toàn mọi migration đã áp dụng.
- [ ] Xác nhận test DB riêng và tài liệu hóa biến `TEST_DATABASE_*`; không dùng app DB cho IT.
- [ ] Giữ DB-free review profile hoạt động và thống nhất hành vi stub có kiểm soát.

**Acceptance:** default `verify`, API-review `verify` và PostgreSQL integration `verify`
đều qua; fresh test schema migrate/validate được. Nếu có database cũ cần bảo toàn,
kiểm chứng upgrade trên bản sao sau khi thống nhất lịch sử; không clean/reset database gốc.
Không sửa warning/cache bằng cách xóa file source hoặc công việc không thuộc pha.

### P1 — Establish Trust in Existing Features

**Dependency:** P0. **Phạm vi:** `accounts/`, `security/`, `catalog/`, `equipment/`,
`inventory/` và các test tương ứng.

- [ ] Chạy và rà coverage của `AccountLoginIT`, `AccountServiceIT`, `AccountLifecycleIT`.
- [ ] Chạy `CatalogServiceIT`, `CatalogConcurrencyIT`, `EquipmentServiceIT`,
      `InventoryServiceIT`, `InventoryConcurrencyIT`, persistence/wiring IT.
- [ ] Kiểm chứng failed-login commit, token replay/revocation, bootstrap và last-manager race.
- [ ] Kiểm chứng active cascade, recipe pricing, stock invariants và các unique constraints.
- [ ] Bổ sung race/rollback còn thiếu theo claim; test service rollback-only không đủ
      chứng minh mọi commit hoặc HTTP permission path.

**Acceptance:** từng UC I/U có evidence cụ thể và giới hạn ghi lại.
Giữ nguyên phần đã đúng, không tái triển khai toàn bộ module.

### P2 — Operational Inputs and Attachments

**Dependency:** P1. **Phạm vi:** `settings/`, `staffing/` phần staff profile,
`attachments/`, cấu hình storage và `compose.yaml` nếu cần.

- [ ] Hoàn thiện policy/settings đọc và lưu, toàn bộ TS01–TS27 và validation liên trường.
- [ ] Tham số mới áp dụng cho phép tính mới; giữ snapshot/cam kết cũ.
- [ ] Hoàn thiện hồ sơ nhân sự, không tự tạo account hoặc suy vai trò từ vị trí chuyên môn.
- [ ] Upload object thật và lưu `Attachment` key/metadata; trả URL từ cấu hình.
- [ ] Chốt cấu hình host endpoint, bucket, credentials và public base URL cho local.
- [ ] Kiểm tra quyền upload/reference, loại tệp/dung lượng theo contract hiện có,
      reference không tồn tại và xử lý thất bại giữa object upload/DB metadata.

**Acceptance:** manager sửa được tham số hợp lệ, caller khác bị chặn; staff profile dùng
được cho capacity; upload và download object local được kiểm chứng. Không có object/key giả
để vượt nghiệm thu ký giấy/chứng từ. Public bucket gồm cả bản ký và chứng từ là rủi ro đã
có trong đặc tả; không tự chuyển private, nhưng phải nhắc rõ trong README.

### P3 — Estimate, Submit and Survey

**Dependency:** P2; đồng bộ policy D9 vào business docs trước triển khai holiday pricing.
**Phạm vi:** `booking/`, phần query `contracts/`/`payments/`,
`accounts/CustomerRepository`, catalog/settings collaborators.

- [ ] Server pricing cho set hoặc danh sách món không rỗng, dịch vụ, thuế, phụ thu và vận chuyển.
- [ ] Áp dụng danh sách ngày lễ âm/dương, mức phụ thu và căn cứ tính được duyệt ở D9;
      không suy mức từ tài liệu lịch sử hoặc tự thêm UC quản lý ngày lễ.
- [ ] Dưới số món khuyến nghị chỉ cảnh báo; radius tham khảo không cảnh báo/chặn.
- [ ] Validate ngày đặt 3–90 theo cấu hình, start/end, bàn bố trí không vượt bàn ăn.
- [ ] Tạm tính không lưu đơn hoặc hold; gửi mới tạo `PENDING`, nhiều bữa cùng một đơn.
- [ ] Đặt hộ xử lý canonical phone/name và xác nhận hồ sơ khi tên khác, không nhân đôi khách.
- [ ] Survey riêng từng bữa, kế hoạch tài nguyên chỉ chỉnh trước nhận đơn.
- [ ] List/detail/history theo owner và quyền, pagination/filter/sort đúng contract.

**Acceptance:** một khách gửi đơn nhiều bữa và tư vấn khảo sát được; caller khác không
đọc/ghi qua ID hoặc danh sách; vượt 20 km vẫn tính delivery đúng, không bị chặn.
Không có hold hoặc contract trước nhận đơn.

### P4 — Reserve Capacity and Issue the Contract

**Dependency:** P3; chốt D7 trước thay đổi HTTP contract.
**Phạm vi:** `booking/BookingService`, `contracts/`, `equipment/EquipmentReservation*`,
staff capacity queries, snapshot persistence và migration cần thiết.

- [ ] Tính equipment demand theo basis và ceiling; reserve null khác reserve 0.
- [ ] Khả dụng dùng tổng sở hữu dùng được và holds chồng lấn, không trừ issued hai lần.
- [ ] Staff capacity tính demand của cả bữa đang giữ chưa phân công tên.
- [ ] Bỏ hold hết hạn trong đọc/check/command; kiểm tra overlap ngay trong cùng đơn.
- [ ] Nhận đơn nguyên tử với contract issue và hold tạm TS06; từ chối có lý do.
- [ ] Snapshot mọi bữa, đơn giá, tên, điều khoản, compensation và content version;
      phân biệt quotation validity TS05 với hạn xác nhận/cọc TS06.

**Acceptance:** hai đơn cạnh tranh capacity cuối chỉ một đơn nhận được;
đơn có một bữa thiếu rollback toàn bộ; retry không tạo contract/hold thứ hai.
Thay catalog/settings sau phát hành không đổi nội dung đã phát hành.

### P5 — Confirm, Pay and Activate

**Dependency:** P4 và attachment của P2. Manual payments triển khai được trước;
online integration bị chặn tại adapter cho đến khi chốt D6.
**Phạm vi:** `contracts/` confirmations, `payments/`, payment request persistence,
`equipment/` hold promotion.

- [ ] Online confirmation đúng customer/version; paper confirmation có attachment và audit.
- [ ] Thu tay, lịch sử và phân bổ chính xác, không chéo hợp đồng và không lặp deposit.
- [ ] Confirm trước/thu trước đều chỉ active khi đủ cả hai điều kiện.
- [ ] Online request có QR/expiry TS07, amount/target/addendum đúng nghĩa vụ.
- [ ] Callback được xác thực, đối chiếu reference/request/amount; unique external reference.
- [ ] Duplicate/out-of-order callback không ghi tiền hai lần; late success vẫn ghi thu
      và nghĩa vụ hoàn, không hồi sinh giữ chỗ đã hết hạn.

**Acceptance:** ma trận confirm/payment/expiry có commit state kiểm tra được.
Test adapter deterministic chỉ là evidence cho orchestration. UC-HD-03 chỉ hoàn thành
khi adapter đối tác được chọn chạy sandbox và xác minh signature/replay theo contract thật.
Nếu hoãn adapter, đánh dấu rõ backend chưa hoàn thành toàn bộ phạm vi, không gọi local-complete.

### P6 — Amend, Cancel and Refund

**Dependency:** P5; chốt D1–D3 trước triển khai nhánh hủy liên quan.
**Phạm vi:** `contracts/Addendum*`, cancellation persistence, `payments/`,
reservation release và assignment cancellation.

- [ ] Đổi món trước hạn, chỉ thay không thêm; đổi bàn dùng baseline gốc và tổng giảm lũy kế.
- [ ] Tăng trên 3 bàn/lần có extra deposit theo quy tắc; không dời ngày.
- [ ] Một phụ lục mở/bữa; chỉ apply sau xác nhận, đủ cọc và recheck capacity.
- [ ] Hủy cả đơn pending hoặc các bữa được phép; không hủy khi đã phục vụ.
- [ ] Tính tier từ requested time, required-deposit basis và excess prepayment từng bữa;
      no-show không cộng lại nghĩa vụ đã giữ.
- [ ] Refund due và hoàn tiền có evidence, allocations, audit, chống replay và over-refund.

**Acceptance:** các ranh giới 30/15 ngày, 5/3 ngày, 15% giảm lũy kế và tăng 3/4 bàn;
race phụ lục/cọc/hủy; hủy một bữa không thay bữa khác; đồ đã xuất vẫn còn nghĩa vụ thu hồi.

### P7 — Operate, Count and Settle

**Dependency:** P5; P6 để nghiệm thu nhánh hủy; chốt D5 trước đổi hành vi draft bị hủy.
**Phạm vi:** `staffing/`, `equipment/`, progress trong `booking/`,
`payments/MealSettlement`, `contracts/` closing.

- [ ] Phân công người active, không trùng, arrival lead time, 12h/ngày và 8h nghỉ theo cấu hình.
- [ ] Ca qua nửa đêm tính đúng ngày nghiệp vụ; định mức gợi ý không thành ngưỡng chặn cứng.
- [ ] State transition có actor/time, không skip hoặc quay lùi tùy ý.
- [ ] Nối xuất/đếm hiện có với reservation thật và kiểm tra ready stock tại lúc xuất.
- [ ] Conservation từng dòng; compensation snapshot và ngưỡng miễn 1% không trừ hai lần.
- [ ] Cleaning buffer vẫn giữ capacity sau đếm; restore/dispose là thao tác riêng.
- [ ] Settlement = nghĩa vụ hợp lệ + compensation − thu + hoàn, count là điều kiện đóng.
- [ ] Bữa hủy giữ `CANCELLED`, tự đóng settlement khi đủ điều kiện; late funds mở lại
      nghĩa vụ quyết toán/hoàn. Đồng bộ terminal state toàn contract theo D8.

**Acceptance:** một hành trình phục vụ và một hành trình hủy sau xuất chạy được qua
API thật; retries/concurrent count không đổi stock hai lần; không đóng khi còn số dư
hoặc thiếu count; không phát sinh deferred debt.

### P8 — Monthly Inventory and Pricing

**Dependency:** P7 cho dữ liệu phục vụ thật; P1 đã kiểm chứng logic kho độc lập;
chốt D4 cho thao tác chấp nhận food-cost target.
**Phạm vi:** `inventory/`, `catalog/` pricing, `settings/`, meal revenue queries.

- [ ] Nối served meals theo tháng `startsAt` VN, chỉ lấy dish revenue và trạng thái phù hợp.
- [ ] Chặn unfinished meal hoặc thiếu dữ liệu giá; không suy revenue từ cash collected.
- [ ] Chốt kỳ tuần tự, weighted average, tồn không vượt khả dụng; zero revenue là undefined.
- [ ] Sửa phiếu invalidates count đã submit; return/reopen có lý do/actor/time.
- [ ] Reopen chỉ kỳ đóng gần nhất và invalidates kỳ draft sau; kiểm tra close/reopen race.
- [ ] Scheduled/catch-up dùng cùng anchor 30 ngày và một batch nguyên tử/tháng;
      quản lý chọn giá nguyên liệu, không tự đổi giá bán món.

**Acceptance:** hành trình qua hai tháng đối chiếu sổ tồn và doanh thu phục vụ;
reopen không để giữ báo cáo đóng sai; undefined food cost không biến thành 0 hoặc
âm thầm ghi đè target.

### P9 — Reviews, Reports and Local Handoff

**Dependency:** P6–P8. **Phạm vi:** `reporting/`, read projections,
`backend/README.md`, `backend/ARCHITECTURE.md`, `backend/AUTHENTICATION.md`
và `AGENTS.md` liên quan nếu workflow thay đổi.

- [ ] Review duy nhất/bữa COMPLETED, đúng người đặt; tư vấn nhập hộ lưu actual actor.
- [ ] Dashboard và alerts theo từng role/block, không trả dữ liệu không có quyền.
- [ ] Báo cáo phân biệt revenue/cash/refund/retained obligation; food cost chỉ kỳ đủ điều kiện.
- [ ] Ingredient margin không được gọi net profit; equipment báo cáo khớp ledger/stock.
- [ ] Fixture và runbook local cho happy path, addendum, cancel/no-show, late payment
      và monthly close; không đặt sẵn password/token vào source.
- [ ] Cập nhật trạng thái implementation, cấu hình, endpoint semantics và các risk đã chấp nhận.

**Acceptance:** báo cáo đối chiếu được dataset đã biết; mọi UC có evidence và owner;
không còn stub thực trong các UC đã nhận đủ scope, không lẫn `api-review` với `api`.

## Decisions and Gates

Đây là các điểm chưa được duyệt, không phải default nghiệp vụ mới.
Approval tài liệu này chấp thuận thứ tự/phạm vi, **không** tự chốt các lựa chọn dưới đây.
Builder có thể lập kế hoạch cho phần không bị chặn; không implement nhánh phụ thuộc
cho đến khi ghi quyết định vào business docs và đồng bộ DTO/OpenAPI/test.

| ID  | Quyết định cần chốt                                                                              | Chặn                    | Đề xuất để thảo luận, chưa được duyệt                                                                       |
| --- | ------------------------------------------------------------------------------------------------ | ----------------------- | ----------------------------------------------------------------------------------------------------------- |
| D1  | Hủy miễn phí/chưa cọc: request thực thi ngay hay thêm bước confirm?                              | P6 cancellation         | Một lệnh immediate để đúng “hủy ngay”; không thêm staff approval                                            |
| D2  | Cancellation preview hết hạn/recalculate thế nào khi tiền, giá hoặc status đổi?                  | P6 cancellation         | Có version/freshness check; giữ requestedAt làm căn cứ tier nhưng không freeze refund vô hạn                |
| D3  | Có cho rút một phần đơn PENDING chưa contract không?                                             | P6 pending withdrawal   | Chỉ toàn đơn theo scope hiện có, từ chối partial cho tới khi đặc tả mở rộng                                 |
| D4  | Quản lý chấp nhận actual food cost có hiệu lực ngay; nguồn mở lại thành outdated, không rollback | P8 target acceptance    | Người dùng đã chọn immediate; lưu nguồn/giá trị/người/thời điểm, không có scheduler tháng sau               |
| D5  | Draft equipment đã CANCELLED có được tạo thay thế dù tối đa một issue/bữa?                       | P7 draft replacement    | Không tự reopen terminal hoặc tạo issue thứ hai khi chưa đổi đặc tả                                         |
| D6  | Chọn payment provider/sandbox và cơ chế xác thực notification nào?                               | P5 online adapter       | Giữ provider-neutral orchestration; không coi DTO notification hiện tại là wire format thật                 |
| D7  | Đã chốt 2026-12-19: acceptance nhận terms/surcharges; contract POST là compatibility adapter     | P4 HTTP boundary        | Cùng atomic accept+issue, giữ response projection của từng route; không có trạng thái nhận mà chưa contract |
| D8  | Contract đóng hoàn toàn vì hủy dùng terminal status nào so với hoàn tất phục vụ?                 | P7 terminal aggregation | Đối chiếu state model và UC-HD-08; giữ nguyên `CANCELLED` ở meal, không tự coi mọi meal terminal là served  |

**Owner decisions — 2026-12-20:** D1 đã được người dùng chọn hủy ngay bằng một lệnh khi chưa cọc,
không staff approval. D2 dùng preview 15 phút: trong thời hạn này, thay đổi tiền/nghĩa vụ
buộc tính lại và xác nhận version mới; hết hạn phải tạo request mới với requestedAt mới.
D3 chỉ cho rút toàn đơn PENDING chưa contract. D5 cho phép draft revision mới trên cùng issue
identity của bữa, giữ cancelled revision và audit; không tạo hai physical issues.
D6 chọn SePay bank-transfer QR, cho phép adapter local trước nhưng actual Test mode còn pending.
Các quyết định này thay thế trạng thái chưa duyệt tương ứng trong bảng; business docs/test
phải được đồng bộ trước implementation nhánh phụ thuộc.

### Additional Gate from Builder Check

**D9 — Holiday surcharge policy: đã chốt ngày 2026-12-17 theo quyền quyết định người dùng giao.**
Đây là policy kinh doanh cho phạm vi local, không phải mức thu pháp định.

| Ngày                       | Lịch                           | Tỷ lệ mặc định |
| -------------------------- | ------------------------------ | -------------: |
| 01/01, 30/04, 01/05, 02/09 | Dương lịch                     |            10% |
| 10/03 — Giỗ Tổ Hùng Vương  | Âm lịch Việt Nam, tháng thường |            10% |
| 01–03/01 — Tết Nguyên đán  | Âm lịch Việt Nam, tháng thường |            20% |

- Căn cứ là ngày địa phương của thời điểm bắt đầu bữa tại `Asia/Ho_Chi_Minh`;
  bữa qua nửa đêm chỉ dùng ngày bắt đầu, không chia khoản theo giờ.
- Phụ thu lễ = tỷ lệ × tổng giá món chuẩn × số bàn ăn, trước thuế.
  Không tính trên dịch vụ, vận chuyển, phụ thu thỏa thuận hoặc compensation.
- Nếu trùng ngày lễ chỉ áp dụng tỷ lệ cao nhất, không cộng dồn.
- Không tính ngày nghỉ bù, ngày giáp lễ hoặc ngày khác ngoài danh sách; tháng nhuận không lặp lễ.
- Giữ độ chính xác khi tính, làm tròn tổng bữa một lần theo TS26 và lưu rounding difference.
- Tỷ lệ 10%/20% là giá trị mặc định có thể cấu hình qua settings; danh sách ngày cố định,
  không thêm UC quản lý ngày lễ. Thay tỷ lệ chỉ tác động phép tính mới, không đổi contract snapshot.
- Ví dụ tiền món 10.000.000đ: lễ thường phụ thu 1.000.000đ; Tết phụ thu 2.000.000đ.
  Dịch vụ và vận chuyển không làm tăng hai khoản phụ thu này.

BR04/UC-DM-07 và bảng TS hiện chưa mô tả đầy đủ policy này. P2 phải đồng bộ business docs,
định nghĩa hai setting tỷ lệ với validation không âm và cập nhật HTTP contract/test trước triển khai;
không tự đánh số lại TS01–TS27. P3 chọn cách xử lý lịch âm Việt Nam sau khi kiểm tra dependency
hiện có; có test ngày chuyển năm, tháng nhuận, overlap và ranh giới múi giờ. Không tự thêm
thư viện hoặc nguồn dữ liệu lịch khi chưa thực hiện quy trình kiểm tra dependency của repo.

Public object storage là risk đã nêu rõ trong đặc tả, không phải lý do tự thay đổi scope.
Không bắt người dùng chọn lại risk này để làm các phần không phụ thuộc.

## Verification Design and Budget

### Claims and Owners

Một người/agent triển khai chịu trách nhiệm evidence của mỗi pha; reviewer kiểm tra
đủ điều kiện, không lặp lại mọi lệnh một cách máy móc. Người dùng sở hữu D1–D9.
Đây là vai trò trách nhiệm, không phải yêu cầu chạy nhiều agent đồng thời.

| Claim                                             | Owner                                  | Evidence tối thiểu                                                   | Giới hạn                                    |
| ------------------------------------------------- | -------------------------------------- | -------------------------------------------------------------------- | ------------------------------------------- |
| Baseline build/schema đúng                        | P0 implementer                         | Ba verify profiles, fresh test DB; upgrade bản sao nếu có lịch sử cũ | Unit test không chứng minh migration        |
| Authentication/catalog/kho hiện có đúng như claim | P1 implementer                         | Existing IT + test mới cho race/rollback thiếu                       | Test dùng mock không chứng minh commit      |
| Giá và thời gian đúng                             | P2–P6 implementer theo policy thay đổi | Unit boundary tables với fixed Clock, số tiền kỳ vọng độc lập        | Không thay test tiền bằng snapshot JSON mù  |
| Capacity/financial effects nguyên tử, không lặp   | P4–P8 implementer tại boundary sở hữu  | PostgreSQL multi-connection race, replay và forced rollback          | Không thay bằng tuần tự hai lần gọi         |
| Role và owner scope đúng qua HTTP                 | Implementer từng pha                   | API-profile integration: owner, stranger, từng role và union roles   | OpenAPI `x-owner-scope` không phải evidence |
| Storage/provider boundary thật hoạt động          | P2/P5 implementer                      | Local object round-trip; provider sandbox verified callbacks         | Test doubles chỉ chứng minh nội bộ          |
| End-to-end và reports đúng                        | P9 implementer                         | Dataset biết trước, các workflow terminal và report reconciliation   | Không cần exhaust toàn bộ tổ hợp UI         |

### Preferred Evidence Path

1. Dùng unit tests cho pure policies và ranh giới thời gian/tiền.
2. Dùng integration tests PostgreSQL thật cho unique constraints, commit/rollback,
   locking và race; dữ liệu riêng có thể dựng/làm sạch an toàn.
3. Dùng API profile HTTP tests cho authentication, ownership, validation và side effects.
4. Dùng một bộ workflow fixture có nhiều bữa/khách/vai trò làm căn cứ reports và runbook.
5. Giữ DB-free `ApiReviewContractIT` cho schema/profile parity, không dùng thay business acceptance.

Đường rẻ hơn khi môi trường DB chưa sẵn: unit + contract; báo rõ **chưa được xác minh DB**.
Đường mạnh hơn chỉ khi claim cần: sandbox provider hoặc process-level smoke,
không thêm dependency hoặc diagnostic endpoint bền vững chỉ vì thuận tiện.
Affordance đề xuất: fixture test và clock điều khiển được, giữ trong test source;
không thêm “admin bypass”, fake payment success hoặc runtime debug API.

### Runnable Gates

Từ root; không chạy Maven đồng thời vào cùng `backend/target`.

```sh
just backend-check
./mvnw -B -ntp -pl backend -am -Papi-review verify
./mvnw -B -ntp -pl backend -am -Pintegration-test verify
```

Integration suite dùng database **test riêng**. Mặc định cấu hình test trỏ
`localhost:5432/mastercookvn_test`; `backend/compose.yaml` cung cấp một lựa chọn riêng
ở `127.0.0.1:5433`. Khi dùng lựa chọn này phải đặt `TEST_DATABASE_URL` tương ứng,
không nhầm với root compose app database. Không khởi động/reset service hoặc database
đang dùng chỉ để audit.

Mỗi pha chạy focused tests khi phát triển; khi đóng pha chạy gate liên quan và
repository checks bắt buộc. Chạy lại evidence khi code/input/environment liên quan đổi;
không chạy lại sandbox/storage test vì thay tài liệu đơn thuần.
Trước commit: format/lint/typecheck theo phạm vi và hướng dẫn repo.

## Builder Discretion

Builder quyết định tên policy/helper, DTO nội bộ, query projections, migration mới sau khi
kiểm tra lịch sử, test fixtures và phân chia commit conventional theo scope cho phép.
Không đổi tên domain, quyền, công thức tiền, state transition hoặc scope để thuận triển khai.
Không cần ước lượng ngày trước khi P0/P1 cho thấy lượng lỗi thực tế và các decision gate được chốt.

## Completion Contract

Chỉ gọi backend hoàn thiện local khi:

- [ ] Toàn bộ 38 UC có acceptance evidence, kể cả online provider boundary nếu không có scope reduction được duyệt.
- [ ] Các quyết định D1–D9 liên quan đã được ghi nhận, không còn hành vi dựa vào phỏng đoán.
- [ ] Ba verify gates qua, migrations an toàn và không giảm tiêu chuẩn kiểm tra.
- [ ] Hai hành trình phục vụ/hủy nhiều bữa, addendum, late funds và monthly close chạy lại được.
- [ ] Ownership, tài chính, stock và reports đối chiếu đúng sau retry/concurrency.
- [ ] Hướng dẫn local và tài liệu trạng thái khớp code; phần chưa kiểm chứng được nêu rõ.

## Documentation Reference

Đã tra cứu Flyway qua Context7 về `DUPLICATE_VERSIONED_MIGRATION`:
[Flyway general error codes](https://github.com/flyway/flyway/blob/main/documentation/Reference/Exit%20codes%20and%20error%20codes/General%20error%20codes.md).
Khuyến nghị unique migration version không thay thế việc kiểm tra lịch sử database thực tế.
