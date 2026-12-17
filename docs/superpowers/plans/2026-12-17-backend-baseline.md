# Backend Baseline Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Khôi phục baseline sạch và xác minh phần backend đã có trước khi thêm workflow.

**Architecture:** Refactor theo trách nhiệm, không đổi HTTP contract hoặc lock protocol. Migration history quyết định cách hòa giải V8. Các test có sẵn là evidence đầu tiên, chỉ thêm test khi có claim chưa được chứng minh.

**Tech Stack:** Existing Java/Spring/Maven/PostgreSQL/Flyway stack trong parent plan.

**Spec:** `docs/superpowers/specs/2026-12-17-backend-completion-design.md`, P0–P1.

## Global Constraints

Kế thừa toàn bộ [parent plan](2026-12-17-backend-completion.md#global-constraints).
Giữ Java 27, `mastercookvn.mastercookvn`, `api-review` DB-free, test DB riêng,
không suppress PMD hoặc sửa migration đã áp dụng.

## Review Focus

- V8 history không rõ: dừng và xin thông tin, không tự suy từ filename.
- Long constructor: giảm trách nhiệm thay vì bọc dependency hoặc chuyển field injection.
- Refactor query: giữ tên/query meaning, pagination và authorization.
- Embedded entity state: giữ tên column và dữ liệu, không drop/recreate bảng.
- Expected authentication errors: failed counters và replay revocation vẫn commit.

---

## File Map

`M/`, `T/`, `R/` theo parent. Dùng `backend/target/pmd.xml` như danh sách quan sát,
không commit artifact. Khi dòng source đổi, tìm symbol thay vì dùng line number cũ.

| Task | Files và trách nhiệm                                                                                                                                                                                                                                                                                                                                                                      |
| ---- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| A1   | `R/db/migration/V8__inventory_workflow.sql`, `V8__remember_manager_assignment.sql`: hòa giải history; `T/persistence/RepositoryWiringIT.java`, `DomainPersistenceIT.java`: fresh schema/constraints; `backend/README.md`: test DB                                                                                                                                                         |
| A2   | `M/accounts/AccountLoginService.java`, `AccountService.java`, `AccountRepository.java`, `BootstrapAdminService.java`, `BootstrapPasswordFile.java`, `DefaultAuthenticationOperations.java`, `TokenLifecycleService.java`: giảm complexity, giữ auth protocol                                                                                                                              |
| A3   | `M/catalog/CatalogService.java`, `DishRepository.java`; `M/equipment/EquipmentService.java`; `M/inventory/IngredientPurchaseRepository.java`, `IngredientPurchaseService.java`, `InventoryClosingService.java`, `InventoryPeriodService.java`, `InventoryValuation.java`, `PriceProposalBatchRepository.java`, `PriceProposalService.java`: responsibilities và query grouping            |
| A3   | `M/booking/Meal.java`, `M/contracts/MealCancellation.java`, `M/settings/BusinessSettings.java`: nhóm state cohesive khi vượt field limit, không đổi columns                                                                                                                                                                                                                               |
| A4   | Controllers/services dài tham số của `booking`, `payments`, `staffing`, `reporting`, `inventory`; `M/inventory/InventoryOperations.java`, `ReviewInventoryOperations.java`; `M/api/ApiExceptionHandler.java`, `ApiReviewConfiguration.java`, `AuthenticationRateLimitFilter.java`; `M/security/ApiSecurityConfiguration.java`, `SecurityProblemHandler.java`: contract-preserving cleanup |
| A5   | Existing account/catalog/equipment/inventory/persistence IT; test mới `T/api/BusinessApiAuthorizationIT.java`, `T/equipment/EquipmentConcurrencyIT.java` nếu coverage chưa có                                                                                                                                                                                                             |

### Task A1: Safe Migration Baseline

**Interfaces:** consumes existing migration SQL và lịch sử schema thật;
produces một migration chain duy nhất dùng được cho fresh test DB và database history đã xác minh.
Không chọn version trước khi đọc history; nếu hai history mâu thuẫn, task dừng để thống nhất
upgrade path, không “repair” checksum hoặc đánh dấu applied giả.

- [ ] **Step 1 — Establish failing evidence.** Kiểm tra test DB riêng đã được người vận hành cho phép.
      Đọc history của database cần giữ theo quyền read-only; ghi version, description và checksum,
      không chép credential. Chạy `RepositoryWiringIT` theo focused IT command của parent.
      Expected hiện trạng: migration startup bị chặn bởi duplicate V8 nếu chưa được sửa.
- [ ] **Step 2 — Pin preservation.** Trong `T/persistence/DomainPersistenceIT.java`, thêm
      `migrationPreservesManagerHistoryAndInventoryConstraints`: assert manager-assignment history
      vẫn còn và receipt/period-event constraints tồn tại sau migration.
      Nếu cần upgrade, test trên bản sao có fixture tương ứng đúng history đã xác minh.
- [ ] **Step 3 — Implement migration resolution.** Chỉ đổi version của script được chứng minh
      chưa áp dụng; nếu script đã áp dụng, giữ nguyên và thiết kế forward-only reconciliation.
      Chọn version theo protocol parent; ghi reasoning/upgrade preconditions vào README.
- [ ] **Step 4 — Verify.** Chạy focused `RepositoryWiringIT,DomainPersistenceIT` trên fresh
      test schema và upgrade copy nếu có. Expected: application context/schema validation qua,
      0 test failures; PMD hiện còn lỗi khác phải được báo riêng.
- [ ] **Step 5 — Review and checkpoint.** Review checksum/history evidence trước khi stage
      đúng migration/tests/docs. Commit dự kiến: `fix(backend): reconcile migration history safely`.

### Task A2: Authentication Readability Without Security Regression

**Files:** A2 map; tests hiện có `T/accounts/AccountLoginServiceTest.java`,
`AuthenticationTransactionTest.java`, `TokenLifecycleServiceTest.java`,
`AccountAdministrationTest.java`, `BootstrapAdminServiceTest.java`,
`BootstrapAdminPersistenceContractTest.java`.

**Interfaces:** giữ `AccountLoginService.authenticate(SignIn): AccountView`,
`AccountService.updateAccount(UUID, UpdateAccount): AccountView`,
`TokenLifecycleService.refresh(RefreshCredentials): LoginTokens`,
`BootstrapAdminService.provision(ProvisionManager): UUID` và các shared Operations.
Repository filter có thể đổi nội bộ, caller cùng task phải đổi đồng bộ.

- [ ] **Step 1 — Pin high-risk behavior.** Thêm assertion còn thiếu vào tests tương ứng:
      `failedLoginStillCommitsAtThreshold`, `refreshReplayCommitsFamilyRevocation`,
      `roleUpdateLocksBeforeCountingLastManager`, `bootstrapRejectsUnsafePasswordFile`.
      Assert counter đạt 5, account LOCKED, tất cả families revoked; replay vẫn revoked
      sau transaction trả lỗi; last manager không bị mất. Nếu test đã có, dùng lại.
- [ ] **Step 2 — Verify red/baseline.** Chạy từng test được thêm trước code; test characterization
      đã qua phải ghi là baseline, không giả vờ red. Chạy PMD để xác nhận đúng symbols A2 đang fail.
- [ ] **Step 3 — Refactor cohesive responsibilities.** Tách credential checks, account-update
      validation và password-file preconditions khỏi orchestration khi cần; đặt helper cùng feature.
      Giữ service method transactional boundaries/expected-failure semantics và lock order.
      Constructor trên ngưỡng phải được giảm bằng responsibility thật, không record chứa repositories.
- [ ] **Step 4 — Verify.** Chạy các unit tests trong Files và `AccountLoginIT,AccountServiceIT,AccountLifecycleIT`.
      Expected 0 failures/errors; PMD không còn findings trong files A2.
- [ ] **Step 5 — Review and checkpoint.** Review không lộ secret/token, không thay status/error matrix.
      Commit: `refactor(backend): simplify account orchestration without changing security`.

### Task A3: Domain and Inventory Readability

**Files:** A3 map; tests `T/catalog/CatalogServiceTest.java`, `RecipePricingTest.java`,
`T/equipment/CompensationPolicyTest.java`, `EquipmentServiceIT.java`,
`T/inventory/InventoryValuationTest.java`, `InventoryServiceIT.java`.

**Interfaces:** giữ `CatalogService`/`EquipmentOperations` HTTP outputs,
`EquipmentService.issue(UUID, UUID): IssueView`, `count(UUID, UUID, CountInput): CountView`,
`InventoryClosingService.close(String, UUID): InventoryPeriodView`.
Nếu tách collaborator, facade tiếp tục là boundary của caller; không tạo cycle giữa feature services.

- [ ] **Step 1 — Add characterization where missing.** Test `sameKeyDifferentPayloadDoesNotMoveStock`,
      `countAtOnePercentChargesNothing`, `countAboveThresholdDoesNotDeductThresholdAgain`,
      `receiptEditInvalidatesSubmittedCount`, `entityRefactorRetainsColumnMapping`.
      Assert issued = good + damaged + missing, owned = ready + in-use + damaged,
      số dư không đổi sau rejected replay và snapshots không bị sửa.
- [ ] **Step 2 — Verify baseline.** Chạy focused unit/IT được chạm; ghi test nào đã xanh.
      PMD class complexity/long constructor/fields là failing structural evidence.
- [ ] **Step 3 — Refactor by responsibility.** Tách catalog theo món/recipe, set và dịch vụ;
      equipment theo purchase, issue, count và damage khi cần. Trong inventory gom filter/value
      inputs thực sự liên quan, giữ lock/ledger boundaries. Nhóm Meal schedule/setup,
      cancellation financial state và settings policy thành embeddable/value units cohesive
      khi cần, giữ API DTOs và column mappings cũ. Không dùng JPA entity builder để che field count.
- [ ] **Step 4 — Verify.** Chạy tests trong Files và `DomainPersistenceIT` sau đổi mapping.
      Expected 0 failures/errors và không còn PMD trong A3 files; không cần migration nếu chỉ
      refactor mapping bảo toàn schema. Nếu schema thật sự đổi, dùng forward migration có backfill test.
- [ ] **Step 5 — Review and checkpoint.** Review tổng dependencies có giảm thật và không làm
      stock/recipe side effects lặp. Commit: `refactor(backend): separate catalog and warehouse responsibilities`.

### Task A4: Contract-preserving Query and Profile Cleanup

**Files:** A4 map; tests `T/api/ApiContractShapeTest.java`, `ApiErrorBoundaryTest.java`,
`ApiReviewProfileTest.java`, `ApiReviewContractIT.java`,
`T/security/AuthenticationRateLimitFlowTest.java`.
Create feature-owned query records trong `BookingDtos.java`, `PaymentDtos.java`,
`StaffingDtos.java`, `ReportingDtos.java`, `InventoryDtos.java` khi cần.

**Interfaces:** thay filter arguments dài bằng filter record và `PageQuery`, giữ toàn bộ
HTTP parameter names/defaults. `api` và `api-review` cùng Operations/controller signatures.
Các record tạo trong feature DTO file tương ứng:

- `BookingDtos.OrderFilter(OrderStatus status, LocalDate mealFrom, LocalDate mealTo,
String q, UUID customerId)`.
- `PaymentDtos.PaymentFilter(UUID contractId, TransactionKind kind, PaymentStatus status,
LocalDate from, LocalDate to)`.
- `StaffingDtos.StaffFilter(String q, StaffPosition position, StaffType type, Boolean active)`.
- `StaffingDtos.AssignmentFilter(LocalDate from, LocalDate to, UUID staffId, UUID mealId,
Boolean cancelled)`.
- `ReportingDtos.RevenueFilter(LocalDate from, LocalDate to, ReportGrouping groupBy, String eventType)`.
- `ReportingDtos.EquipmentReportFilter(LocalDate from, LocalDate to, UUID equipmentTypeId,
Boolean belowMinimum)`.
- `ReportingDtos.ReviewFilter(LocalDate from, LocalDate to, Integer rating, String eventType)`.
- `InventoryDtos.PurchaseFilter(LocalDate from, LocalDate to, String q, UUID ingredientId)`.

Service signatures downstream: `orders(OrderFilter, PageQuery)`,
`transactions(PaymentFilter, PageQuery)`, `staff(StaffFilter, PageQuery)`,
`assignments(AssignmentFilter, PageQuery)`, `revenue(RevenueFilter, PageQuery)`,
`equipment(EquipmentReportFilter, PageQuery)`, `reviews(ReviewFilter, PageQuery)`,
`purchases(PurchaseFilter, PageQuery)` với return types cũ.
Inventory facade/Operations/review implementation cùng dùng `PurchaseFilter`.
Account/Dish repository internal filters chỉ gom các inputs liên quan; không đổi public DTO.

- [ ] **Step 1 — Pin contract.** Thêm `queryBindingPreservesEveryExistingFilter` cho các route
      đổi signature; assert thiếu filter giữ default, unknown sort bị từ chối, roles/ownership
      metadata không mất. Thêm `catalogReviewNeverRequiresDatasource` nếu còn chưa có.
- [ ] **Step 2 — Run red/baseline.** Chạy selected API/security tests và API-review IT.
      Failure mong đợi cho catalog review là lỗi dependency thay vì controlled 501; không yêu cầu
      tạo failure giả cho contract hiện đã đúng.
- [ ] **Step 3 — Implement.** Refactor query binding thành record thật; error/security handlers
      nhận object có nghĩa từ framework hoặc collaborator nhỏ, không thay error JSON/status.
      Tách operation-customizer/filter decision blocks theo trách nhiệm. Làm catalog review DB-free
      theo shared-controller/Operations pattern đã có, không profile branch trong endpoint.
- [ ] **Step 4 — Verify full baseline.** Chạy `just backend-format`, `just backend-check`,
      API-review verify rồi integration verify theo thứ tự. Expected cả ba `BUILD SUCCESS`,
      không PMD/Spotless failures. Không dùng cached “missing file” messages làm lý do xóa source.
- [ ] **Step 5 — Review and commit.** Update architecture/README trạng thái chính xác và
      kiểm tra signatures downstream khớp các record trên. Commit:
      `refactor(backend): preserve api contracts with focused query models`.

### Task A5: Database Acceptance of Existing Features

**Files:** existing IT trong File Map; chỉ thêm `BusinessApiAuthorizationIT.java` và
`EquipmentConcurrencyIT.java` nếu claim chưa có test phù hợp. Bao gồm catalog seed tests
đang có trong repo như regression support, không coi seed là UC mới.

**Interfaces:** consumes shared Operations và real repositories, produces evidence cho
UC-TK-01–03, UC-DM-01–05, kho đã triển khai; không thêm production API.

- [ ] **Step 1 — Run complete existing integration suite.** Ghi số test thực tế,
      test profile và database identity; không dùng số 301/12 lịch sử thay kết quả mới.
- [ ] **Step 2 — Add missing decisive tests.** Pin `twoManagerRemovalsPreserveOneActiveManager`,
      `scheduledAndCatchupShareOneMonthlyBatch`, `concurrentPurchaseCodesAreUnique`,
      `twoIssuesCannotOversellReadyStock`, `businessRolesAreEnforcedOutsideReview`.
      Mỗi race dùng independent transactions và barrier; assert committed row counts,
      ending balances và loser có typed conflict, không chỉ assert exception.
- [ ] **Step 3 — Run red and repair only proven defects.** Run selected IT trước fix;
      sửa feature sở hữu invariant, không sửa test cho khớp lỗi.
      A5 chứng minh role gate trên endpoint đã implement; ownership business được chứng minh
      ở C2 trở đi, không gọi business stubs để giả coverage.
- [ ] **Step 4 — Verify all three gates.** Expected 0 failures/errors, migration validation
      qua và build success. Record evidence theo UC trong README hoặc linked handoff.
- [ ] **Step 5 — Review and commit.** Commit: `test(backend): establish database acceptance for implemented features`.
      Chỉ đánh dấu P0/P1 hoàn thành sau khi tests thật sự chạy; môi trường thiếu DB là blocker,
      không phải lý do coi baseline đã đạt.
