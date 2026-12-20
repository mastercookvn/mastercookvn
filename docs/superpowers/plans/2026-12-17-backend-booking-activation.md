# Backend Booking and Activation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Chạy được tạm tính → gửi/khảo sát → giữ tài nguyên/phát hành → ký và cọc.

**Architecture:** Booking sở hữu đơn/bữa, contracts sở hữu nội dung đã phát hành,
payments sở hữu successful transactions/allocations. Capacity và activation là collaborators
có transaction protocol chung, không tạo vòng gọi giữa ba facade services.

**Tech Stack:** Existing Java/Spring/PostgreSQL stack; provider adapter chỉ sau D6.

**Spec:** `docs/superpowers/specs/2026-12-17-backend-completion-design.md`, P3–P5.

## Global Constraints

Kế thừa [parent plan](2026-12-17-backend-completion.md#global-constraints).
Accept+issue nguyên tử, 24h hold, 15m QR, immutable snapshots, cọc mặc định 50–100%.
Không nhận giá, payment status hoặc availability do client tự khai.

## Review Focus

- Nhiều bữa trong cùng đơn có thể tự cạnh tranh tài nguyên.
- Unnamed planned staff demand vẫn chiếm capacity, không chờ phân công tên.
- Confirm trước/pay trước cho cùng committed state, kể cả concurrency.
- Expiry không phụ thuộc cron; tiền muộn lưu thu và refund due, không hồi sinh giữ.
- Payment callback draft hiện có không phải wire format/signature của đối tác thật.

---

## File Map

| Task | Files và trách nhiệm                                                                                                                                                                                                                                                                                                         |
| ---- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| C1   | Modify `M/booking/BookingService.java`, `BookingDtos.java`; create `M/booking/MealPricing.java`, `HolidaySurchargePolicy.java`, `T/booking/MealPricingTest.java`, `HolidaySurchargePolicyTest.java`                                                                                                                          |
| C2   | Modify `M/booking/Order.java`, `Meal.java`, `MealDish.java`, `MealService.java`, `MealPrice.java`, `OrderRepository.java`, `MealRepository.java`, `BookingService.java`; `M/accounts/CustomerRepository.java`; create `T/booking/BookingServiceIT.java`, `BookingOwnershipIT.java`                                           |
| C3   | Modify `M/booking/SiteSurvey.java`, `SurveyAnswer.java`, `BookingService.java`; create `T/booking/SurveyServiceIT.java`                                                                                                                                                                                                      |
| C4   | Create `M/booking/ResourceAvailability.java`, `ResourceCapacityGuard.java`, `T/booking/ResourceAvailabilityIT.java`; modify resource reservation/repository queries trong `equipment/`, `staffing/`; migration suffix `resource_capacity_guard`                                                                              |
| C5   | Modify `M/booking/BookingController.java`, `BookingService.java`, `M/contracts/ContractController.java`, `ContractService.java`, `Contract.java`, `ContractRepository.java`; create `M/contracts/ContractIssuance.java`, `T/contracts/ContractIssuanceIT.java`; migration suffix `contract_snapshots_and_requests`           |
| C6   | Modify `M/contracts/DocumentConfirmation.java`, `ContractService.java`, `M/payments/PaymentService.java`, `PaymentTransaction.java`, `PaymentAllocation.java`, `PaymentTransactionRepository.java`; create `M/contracts/ContractActivation.java`, `T/contracts/ContractActivationIT.java`, `T/payments/ManualPaymentIT.java` |
| C7   | Create `M/payments/OnlinePaymentRequest.java`, `OnlinePaymentRequestRepository.java`, `PaymentProvider.java`, `T/payments/OnlinePaymentIT.java`, `PaymentProviderSandboxIT.java`; modify `PaymentService.java`, `PaymentController.java`, `PaymentDtos.java`; migration suffix `online_payment_requests`                     |

Migration suffixes mô tả trách nhiệm; version cấp tại execution theo A1/parent.
Thêm persistence cho replay/version/constraints khi schema cũ thiếu; không chỉ thay stub body.

### Task C1: Server Pricing and Non-binding Estimates

**Interfaces:**

- `BookingService.estimate(EstimateInput): EstimateView`.
- New `MealPricing.quote(MealInput, BusinessSettingsView, BigDecimal distanceKm,
BigDecimal agreedSurcharge): PriceBreakdown`; `distanceKm == null` nghĩa chưa khảo sát.
- New `HolidaySurchargePolicy.rate(LocalDate serviceDate, BigDecimal holidayRate,
BigDecimal tetRate): BigDecimal`; `serviceDate` đã là ngày VN.
- Estimate load settings một lần và dùng cùng snapshot cho mọi bữa.

- [x] **Step 1 — Write failing tests.** `MealPricingTest`:
      `menuPriceIsSumOfDishes`, `rejectsEmptyOrMixedMenuSelection`,
      `unavailableDishCannotBeBooked`, `fewerThanSixDishesOnlyWarns`,
      `deliveryAtTenAndBeyondTwentyKilometres`, `roundsFinalMealOnly`,
      `datesAtThreeAndNinetyDays`, `estimateHasNoPersistenceSideEffects`.
      Assertions chính xác:

  ```java
  assertEquals(0, at10Km.deliveryFee().compareTo(BigDecimal.ZERO));
  assertEquals(0, at25Km.deliveryFee().compareTo(new BigDecimal("225000")));
  assertEquals(0, halfStep.total().compareTo(new BigDecimal("1000500")));
  assertFalse(estimate.binding());
  ```

  `halfStep` là tổng trước làm tròn `1000250`. Setup tables > serving tables phải reject.

- [x] **Step 2 — Pin D9.** `HolidaySurchargePolicyTest`: solar dates, Tết days 1–3,
      lunar 10/03 tháng thường, highest-only khi trùng, ngày thường 0, không nghỉ bù/tháng nhuận.
      Cross-check lunar test dates bằng nguồn lịch Việt Nam độc lập trước khi chọn implementation.
      Với food subtotal 10.000.000đ, assert holiday 1.000.000đ, Tết 2.000.000đ;
      thêm service/delivery không tăng holiday base. UTC timestamp rơi ngày khác VN dùng ngày VN.
- [x] **Step 3 — Verify red.** Run focused `MealPricingTest,HolidaySurchargePolicyTest`;
      expected chưa có calculator hoặc estimate còn 501. Không chọn library lịch âm trước
      khi kiểm tra dependencies và current docs; thêm dependency phải theo B3 review protocol.
- [x] **Step 4 — Implement.** Dùng server catalog, exact decimals, final-only half-up TS26,
      cộng delivery một lần, phụ thu lễ và thỏa thuận tách căn cứ dù DTO tổng hợp.
      Validate chronology/advance days từ Clock; eventType vẫn free text.
      Không tạo order/meal/hold từ estimate.
- [x] **Step 5 — Verify.** Run focused tests + parent gates phù hợp.
- [x] **Step 6 — Review and commit.** `feat(backend): calculate non-binding booking estimates`.

**Acceptance checkpoint (2026-12-18):** 446 unit tests, 111 integration tests không skip
(gồm anonymous estimate API và real storage smoke), 14 API-review tests; tất cả parent gates,
PMD và formatting pass. Người dùng cho phép Time4J 5.9.4; ngày âm được đối chiếu lịch Việt Nam
độc lập trước implementation. RED ban đầu là thiếu calculator/types ở compile time;
các ca API, tháng nhuận và số lẻ bổ sung sau implementation không được ghi nhận là test-first RED.
Self-review trực tiếp, không delegated reviewer theo yêu cầu người dùng.

### Task C2: Submit and Query Multi-meal Orders Safely

**Interfaces:** `createOrder(UUID, CustomerOrderInput): OrderView`,
`createOnBehalf(UUID, OnBehalfOrderInput): OrderView`,
`orders(OrderFilter, PageQuery): PageResponse<OrderSummary>`,
`order(UUID): OrderView`, `meals(LocalDate, LocalDate, MealStatus, PageQuery): PageResponse<MealSummary>`,
`meal(UUID): MealView`. Filter record theo A4.

- [x] **Step 1 — Write failing IT.** `BookingServiceIT`: `allMealsCreatedAtomically`,
      `sameKeyReplaysSameOrder`, `differentPayloadWithSameKeyConflicts`,
      `onBehalfMatchesCanonicalPhoneWithoutOverwritingCustomer`,
      `differentExistingNameNeedsConfirmedCustomerId`, `concurrentCustomerLinkCreatesOneProfile`.
      Assert 2 requested meals → one PENDING order/two meals/no contract/no holds;
      invalid second meal → no persisted order; actor lấy từ CurrentAccount.
- [x] **Step 2 — Pin ownership.** `BookingOwnershipIT`: owner sees own list/detail,
      stranger cannot read order/meal or widen scope using customerId, consultant has allowed
      on-behalf access, missing/invalid bearer không được bypass. Test pagination/sort/filter
      không lộ count của khách khác.
- [x] **Step 3 — Verify red.** Focused `BookingServiceIT,BookingOwnershipIT`; expected 501.
- [x] **Step 4 — Implement.** One transaction for order/customer linking/meal selection/pricing;
      reuse canonical identity behavior, unique constraints và safe typed conflicts.
      Add durable request fingerprint/actor/key constraint where missing; no app-only precheck.
      Query owner predicates trước mapping/pagination; filter unsupported sorts through allowlist.
- [x] **Step 5 — Verify.** Focused DB/API tests, migration validation, full gates.
- [x] **Step 6 — Review and commit.** `feat(backend): submit and query scoped multi-meal orders`.

**Acceptance checkpoint (2026-12-18):** 446 unit tests, 124 integration tests không skip
(gồm real bearer ownership, hai race dùng transaction độc lập và storage smoke),
14 API-review tests; backend check, migration validation, PMD và formatting pass.
Các ca submission/ownership ban đầu đã fail 501 trước implementation; concurrency,
giá trị số lẻ và filter bổ sung sau implementation không được ghi nhận là test-first RED.
`concurrentCustomerLinkCreatesOneProfile` nằm trong `BookingConcurrencyIT` để kiểm tra
transaction đã commit, không đặt trong test rollback của `BookingServiceIT`.
Self-review trực tiếp theo yêu cầu không subagent. Dừng sau C2; chưa bắt đầu C3.

### Task C3: Survey and Resource Plans

**Interfaces:** `BookingService.survey(UUID, SurveyInput): SurveyView`,
`resourcePlan(UUID, ResourcePlanInput): MealView`; consumes MealPricing C1.

- [x] **Step 1 — Write failing IT.** `SurveyServiceIT.surveyIsPerMeal`,
      `surveyAfterAcceptanceRejected`, `distanceNeverBlockedByReferenceRadius`,
      `equipmentWindowIncludesCleaningBuffer`, `resourcePlanDoesNotReserveCapacity`.
      Assert survey 25km → delivery225000; other meal unchanged;
      staff window = startsAt−3h đến endsAt; equipment window manually supplied must cover
      service/return+12h theo policy, không tự tính travel route.
- [x] **Step 2 — Verify red.** Focused `SurveyServiceIT`; expected 501.
- [x] **Step 3 — Implement.** Save survey answers/surcharge actor/time atomically,
      recalculate working price once, persist plan and manual equipment additions.
      Reject duplicate equipment IDs or ambiguous plan lines rather than silently double-count.
- [x] **Step 4 — Verify.** Focused IT + parent gates.
- [x] **Step 5 — Review and commit.** `feat(backend): record meal surveys and resource plans`.

**Acceptance checkpoint (2026-12-19):** 446 unit tests, 132 integration tests không skip
(gồm real storage smoke), 14 API-review tests; toàn bộ parent gates, PMD và formatting pass.
Sáu ca IT đầu đã fail tại stub trước implementation; hai ca manual-demand/repricing bổ sung
sau implementation không được ghi nhận test-first RED. Self-review trực tiếp theo yêu cầu
không subagent. Survey giữ tiền món/dịch vụ đã gửi, chỉ tính lại delivery/phụ thu/thuế/làm tròn
theo một policy snapshot hiện hành. Manual demand lưu riêng, không tạo giữ chỗ.
Khung nhân sự dự kiến vẫn là giá trị suy ra, được expose/test tại C4 availability,
không thêm khung lưu trữ riêng trong C3. Window dụng cụ tối thiểu đến cuối bữa + buffer;
không tự suy diễn lộ trình hoặc thời điểm thu hồi khác từ dữ liệu không có.

### Task C4: Capacity, Holds and Expiry

**Interfaces:** `BookingService.availability(UUID): AvailabilityView`;
new `ResourceAvailability.check(UUID orderId): AvailabilityView`,
`reserve(UUID orderId, UUID contractId, OffsetDateTime expiresAt): void`;
new `ResourceCapacityGuard.lock(): void`, requiring an existing caller transaction.
Reserve rechecks capacity after lock, không dùng AvailabilityView từ client.

**Lock protocol chosen for local scope:** singleton capacity-guard row serializes capacity
writers, tránh phantom overlap khi chưa có hold row. Sau guard: order → contract → meal IDs
ascending UUID → equipment type IDs ascending → Staff IDs ascending khi cần.
Expiry/promotion/addendum và writers đổi usable stock/staff capacity dùng cùng guard;
không gọi provider/storage network trong lock. Không mở account write locks từ workflow này.

- [x] **Step 1 — Write failing IT.** `ResourceAvailabilityIT`:
      `overlapWithinOneOrderCountsBothMeals`, `unnamedStaffDemandConsumesCapacity`,
      `nullReserveUsesTenPercentButZeroDoesNot`, `personBasisUsesServingTablesTimesTen`,
      `expiredHoldsDisappearWithoutScheduler`, `belowMinimumWarnsButShortageBlocks`,
      `issuedStockNotDeductedTwiceFromFutureCapacity`, `twoAcceptancesCannotOversell`,
      `namedAssignmentsDoNotDoubleConsumeTheirMealPlan`, `capacityDropAndAcceptanceSerialize`.
      Demand test: rate1 × tables10 ×1.10 →11; explicit reserve0 →10.
- [x] **Step 2 — Verify red.** Focused `ResourceAvailabilityIT` with deterministic
      multi-connection barrier; expected missing holds/capacity behavior, not a timing-dependent test.
- [x] **Step 3 — Implement.** Add guard migration/repository, interval queries with shared
      overlap semantics, whole-order demand aggregation and atomic expiry cleanup.
      Availability reads must exclude expired holds; transition/cleanup occurs under guarded command.
      Wire guard into existing stock/capacity writers without reversing A2 account protocol.
- [x] **Step 4 — Verify.** Focused IT, `EquipmentServiceIT`, `StaffProfileIT`,
      all parent gates. New reservations cannot exceed usable capacity. Theo quyết định người dùng,
      kiểm kê hư/mất vẫn commit sự kiện vật lý và giữ cam kết cũ; expose shortage, không tự hủy holds.
- [x] **Step 5 — Review and commit.** `feat(backend): enforce atomic resource capacity and hold expiry`.

**Acceptance checkpoint (2026-12-19):** 446 unit tests, 148 integration tests không skip
(gồm real storage smoke), 14 API-review tests; PMD zero, 481 Java files formatting-clean.
Chín ca capacity ban đầu được chạy RED trước implementation; race nằm trong
`ResourceCapacityConcurrencyIT`, dùng primitive giữ trong transaction độc lập, không giả định
HTTP acceptance đã triển khai. Các ca overnight, external unnamed hold và race bổ sung sau
implementation không được ghi nhận test-first. Regression inactive/manual và catalog snapshot,
cùng demand 10.000 người gây StackOverflow, đã được xem RED rồi GREEN trước chốt gates.
Người dùng chọn ghi nhận mất/hư đúng thực tế, giữ cam kết và expose shortage; race kiểm tra cả
stock conservation, giữ nguyên holds, shortage hiển thị và từ chối lần giữ mới. Self-review trực tiếp,
không delegated reviewer.

### Task C5: Atomic Acceptance and Contract Issuance

**Gate resolved (D7, 2026-12-19):** Người dùng chọn acceptance command. `POST /orders/{orderId}/acceptance`
nhận `IssueContractInput` (terms/surcharges); `POST /orders/{orderId}/contract` giữ làm compatibility adapter
vào cùng atomic accept-and-issue operation. Giữ response projection hiện có của từng route;
không route nào được accept mà chưa issue. Update business docs, controllers, DTOs/OpenAPI trước code.
Không có hai lần commit “accept then issue”.

**Interfaces:** preserve `ContractService.preview(UUID, IssueContractInput): ContractView`,
`issue(UUID, UUID, IssueContractInput): ContractView`; new
`ContractIssuance.acceptAndIssue(UUID orderId, UUID key, IssueContractInput): ContractView`.
`BookingService.accept(UUID, UUID, IssueContractInput): OrderView` là acceptance adapter theo D7.
`BookingService.reject(UUID, RejectOrder): OrderView` remains independent.

- [x] **Step 1 — Write failing IT.** `ContractIssuanceIT`:
      `acceptCreatesOneContractAndEveryHold`, `oneShortMealRollsBackWholeAcceptance`,
      `concurrentReplayCreatesOneSnapshot`, `changedReplayPayloadConflicts`,
      `catalogAndSettingsChangesDoNotRewriteIssuedContent`, `rejectionRecordsReasonAndActor`.
      Assert 2 meals → one issued contract and all required holds; no partial acceptance.
      Content version changes when preview content differs; TS05 and TS06 are distinct deadlines.
- [x] **Step 2 — Verify red.** Focused `ContractIssuanceIT`; expected 501 or missing atomic state.
- [x] **Step 3 — Implement.** Guarded transaction acquires protocol C4, validates pending state,
      surveys/plans/catalog, captures names/quantities/prices/tax/terms/compensation, persists
      immutable issued snapshot+version and 24h holds, then returns committed view.
      Unique order→contract and scoped idempotency constraints prevent duplicate issuance.
      Reject read-only preview side effects; reject IDs/surcharges outside the same order.
- [x] **Step 4 — Verify.** Focused IT and all gates, plus API-review to detect contract drift after D7.
- [x] **Step 5 — Review and commit.** `feat(backend): accept orders and issue contracts atomically`.

**Acceptance checkpoint (2026-12-19):** 446 unit tests, 157 integration tests không skip
(gồm real storage smoke), 14 API-review tests; tất cả parent gates, PMD và formatting pass.
Sáu characterization ban đầu đã fail với 501 trước implementation; ca concurrent replay chạy
trong `ContractIssuanceConcurrencyIT` bằng hai transaction độc lập và kiểm tra dữ liệu committed.
Ca concurrency, HTTP adapters và validation bổ sung sau implementation không được ghi là initial RED.
Preview không ghi dữ liệu; hai HTTP adapters giữ response projection riêng nhưng dùng chung
atomic operation và actor/key replay. Snapshot envelope lưu cả policy và customer identity;
phụ thu explicit phải khớp survey agreement. Self-review trực tiếp theo yêu cầu không dùng subagent.
Người dùng yêu cầu hoàn thành C5 rồi dừng; chưa bắt đầu C6.

### Task C6: Confirmations, Manual Payments and Activation

**Interfaces:** `ContractService.confirm(UUID, OnlineConfirmation): ContractView`,
`paper(UUID, PaperConfirmation): ContractView`, `contract(UUID): ContractView`,
`contracts(ContractStatus, UUID, String, PageQuery): PageResponse<ContractSummary>`;
`PaymentService.manual(UUID, UUID, ManualPaymentInput): PaymentView`,
`transactions(PaymentFilter, PageQuery): PageResponse<PaymentView>`;
new `ContractActivation.activateIfEligible(UUID contractId): void`.
Activation called in the guarded transaction and checks current DB state, not supplied flags.

- [x] **Step 1 — Write failing IT.** `ContractActivationIT`:
      `confirmThenPayEqualsPayThenConfirm`, `staleContentVersionConflicts`,
      `wrongCustomerCannotConfirm`, `paperNeedsCompletedCorrectPurposeAttachment`,
      `expiryAtBoundaryCannotPromoteHolds`, `concurrentConfirmAndPaymentActivateOnce`.
      `ManualPaymentIT`: `allocationsMustEqualAmountAndBelongToContract`,
      `duplicateKeyDoesNotDoubleCollect`, `classifiesDepositAndExcessOnce`,
      `lateManualFundsCreateRefundDueWithoutReactivation`.
- [x] **Step 2 — Verify red.** Focused two IT classes, independent-connection commit checks.
- [x] **Step 3 — Implement.** Version-checked confirmation/audit, immutable successful
      payments and allocations, same-contract constraints, allowed deposit bounds.
      Activation under C4 locks requires confirmation+enough deposit before deadline,
      promotes every hold once. Successful late receipt remains recorded and excluded from
      capacity resurrection. Owner-scoped transaction/contract queries share C2 authorization.
- [x] **Step 4 — Verify.** Focused IT, authorization tests, three gates.
- [x] **Step 5 — Review and commit.** `feat(backend): confirm contracts and activate deposits safely`.

**Acceptance checkpoint (2026-12-20):** 446 unit tests, 176 integration tests không skip
(gồm real storage smoke), 14 API-review tests; cả ba parent gates, PMD và formatting pass.
Mười ca activation/manual receipt ban đầu đã fail với 501 trước implementation. Concurrency
được kiểm tra trong `ContractActivationConcurrencyIT` bằng transaction độc lập và dữ liệu committed;
các ca concurrency, query và constraint bổ sung sau implementation không được ghi là initial RED.
Regression chuyển allocation đã fail trước bản sửa V21; không sửa migration V20 đã áp dụng.
Ngưỡng cọc từng bữa phân bổ VNĐ nguyên theo largest remainder, tie theo UUID, tổng đúng cọc hợp đồng.
Self-review trực tiếp theo yêu cầu không dùng subagent; C7/provider acceptance chưa hoàn thành.

### Task C7: Verified Online Payment Boundary

**Gate:** D6 selects provider, sandbox credentials and official signature/replay contract.
Internal orchestration can be tested first; UC-HD-03 remains incomplete until real adapter passes.

**D6 adapter contract (2026-12-20):** Người dùng chọn SePay bank-transfer QR và cho phép
implementation/test local trước; Test mode thực tế vẫn là acceptance riêng, chưa hoàn thành.
`PaymentProvider.create(UUID, BigDecimal): ProviderRequest` tạo mã chuyển khoản và URL
`https://vietqr.app/img` theo tài liệu chính thức, không gọi mạng trong transaction.
`verify(String authorization, PaymentNotification): VerifiedPayment` kiểm tra API key
`Authorization: Apikey ...` trước business locks, đúng tài khoản, chiều `in`, số tiền VNĐ nguyên,
native event `id`, reference và thời gian Việt Nam. Native JSON thay draft `succeeded`.
Callback thành công trả HTTP 200 `{"success":true}`; retry cùng event không ghi hai lần.
Mã request dùng prefix `MC`, suffix 25 ký tự base36 từ UUID (không cắt bớt định danh);
Test mode phải cấu hình template tương ứng. QR 15 phút không kéo dài hold 24 giờ.
Tài liệu: SePay `sepay-webhooks/tich-hop-webhook`, `tao-qr-va-form-thanh-toan`,
`sepay-webhooks/test-mode/bat-dau-nhanh`. Không tự mở tunnel hoặc ghi secret vào repository.

**Interfaces:** existing `PaymentService.online(UUID, UUID, OnlinePaymentInput): OnlinePaymentView`,
`onlineStatus(UUID): OnlinePaymentView`, `notification(String, PaymentNotification): void`
is a draft boundary, not a promise to preserve a wrong wire format.
New `PaymentProvider` owns request/verified-notification mapping; exact methods and input bytes/headers
must be recorded from D6 provider docs before writing adapter, not guessed here.

- [x] **Step 1 — Resolve and record D6.** Fetch current provider docs/SDK version and define
      exact request, raw-body/header authentication, event identifiers, expiry/status behavior,
      amount/currency/reference checks and expected retry responses. Update DTO/controller/OpenAPI
      if raw payload is needed; public callback cannot trust a `succeeded` Boolean.
- [x] **Step 2 — Write failing tests.** `OnlinePaymentIT`:
      `requestExpiresAfterFifteenMinutes`, `rejectsForeignMealOrAddendum`,
      `notificationRequiresValidSignature`, `amountOrReferenceMismatchDoesNotCollect`,
      `replayedAndConcurrentNotificationsRecordOnce`, `pendingStatusCannotUndoSuccess`,
      `lateSuccessRecordsMoneyAndRefundDue`, `providerFailureLeavesRetryableRequest`.
      Assert unknown/forged events cannot create successful transaction or activate holds.
- [x] **Step 3 — Verify red.** Focused `OnlinePaymentIT` with deterministic adapter;
      expected 501/missing persistence. Do not use sandbox as the only deterministic test.
- [x] **Step 4 — Implement.** Persist stable request/idempotency before external call,
      reconcile uncertain provider responses, unique successful external reference.
      Verify notification outside business locks, then guarded transactional ledger/activation.
      Never hold database transaction during provider network call or log secret/full payload.
- [ ] **Step 5 — Verify sandbox.** `PaymentProviderSandboxIT` verifies actual
      signed success, rejected forged notification, repeat delivery and status reconciliation.
      Run all gates; skipped sandbox does not satisfy C7.
- [ ] **Step 6 — Review and commit.** `feat(backend): integrate verified online payment notifications`.

**Local checkpoint, không phải completion C7:** Bốn request cases đã RED với 501 trước code;
native authentication cũng RED trước wiring. Status reread và hai minimum-allocation regressions
đã được chạy RED rồi GREEN. HTTP/native replay, committed concurrency và các ca allocation bổ sung
sau implementation không được ghi nhận là initial test-first RED. QR bank-transfer không gọi remote
create API nên không giả lập uncertain remote creation; stable request được persist cùng transaction.
Khi còn awaiting activation, request phải đủ minimum còn thiếu của các bữa đã chọn; allocation cấp
đủ minimum từng bữa trước khi chia phần prepayment dư, có trừ manual receipts trước đó.
Actual provider Test mode vẫn chưa chạy và Step 5 không được đánh dấu hoàn thành bằng test local.

Local parent gates ngày 2026-12-20: 449 unit tests, 190 IT không skip (gồm real object-storage
smoke), 14 API-review tests, PMD zero và 534 Java files clean. Local review/commit là checkpoint
được người dùng cho phép, không thay thế Step 5 hoặc ghi nhận toàn task C7 hoàn thành.
