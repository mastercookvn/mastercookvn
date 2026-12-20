# Backend Changes and Operations Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Hoàn thiện phụ lục, hủy/hoàn, phân công, phục vụ, thu hồi và quyết toán.

**Architecture:** Các command thay đổi nghĩa vụ hoặc capacity dùng protocol C4;
issued document không sửa đè. Payments/refunds là ledger, settlement là kết quả đối chiếu
với nghĩa vụ, không phải một số dư độc lập tùy ý ghi.

**Tech Stack:** Existing Java/Spring/PostgreSQL stack, collaborators C1–C6.

**Spec:** `docs/superpowers/specs/2026-12-17-backend-completion-design.md`, P6–P7.

## Global Constraints

Kế thừa [parent plan](2026-12-17-backend-completion.md#global-constraints).
Đổi món ≥5 ngày, đổi bàn ≥3 ngày, tổng giảm ≤floor(15% bàn gốc), tăng >3 bàn/lần
thêm cọc 50% phần tăng theo đặc tả. Không dời ngày, không thêm món.
Assignment ≤12h/ngày và nghỉ ≥8h; cleaning12h, miễn compensation khi loss≤1%.

## Review Focus

- Hai phụ lục cùng bữa hoặc thay đổi đúng lúc thanh toán không được apply kép.
- Cancellation requestedAt không biến preview cũ thành cam kết hoàn vô hạn.
- Hủy sau xuất không xóa nghĩa vụ count hoặc giải phóng cleaning sớm.
- Ca qua ngày phải tính giờ trên từng ngày VN, rest xét ca liền kề.
- Late funds sau đóng phải mở lại nghĩa vụ, không đổi meal CANCELLED thành COMPLETED.

---

## File Map

| Task | Files và trách nhiệm                                                                                                                                                                                                                                                                                                                                 |
| ---- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| D1   | Modify `M/contracts/ContractService.java`, `Addendum.java`, `AddendumRepository.java`, `DocumentConfirmation.java`, `ContractDtos.java`; create `T/contracts/AddendumServiceIT.java`; migration suffix `addendum_versions_and_constraints`                                                                                                           |
| D2   | Modify `M/contracts/MealCancellation.java`, `ContractService.java`, `ContractDtos.java`; create `M/contracts/CancellationPolicy.java`, `CancellationFacts.java`, `CancellationRequest.java`, `CancellationRequestRepository.java`, `T/contracts/CancellationPolicyTest.java`, `CancellationServiceIT.java`; migration suffix `cancellation_requests` |
| D3   | Modify `M/payments/PaymentService.java`, `PaymentAllocation.java`, `PaymentTransactionRepository.java`; create `T/payments/RefundServiceIT.java`                                                                                                                                                                                                     |
| D4   | Modify `M/staffing/StaffingService.java`, `StaffAssignment.java`, `StaffAssignmentRepository.java`; create `T/staffing/StaffAssignmentIT.java`                                                                                                                                                                                                       |
| D5   | Modify `M/staffing/StaffingService.java`, `M/equipment/EquipmentService.java` và A3 collaborators, `EquipmentReservation.java`/repository, `M/booking/Meal.java`; create `T/booking/MealProgressIT.java`, `T/equipment/EquipmentWorkflowIT.java`                                                                                                     |
| D6   | Modify `M/contracts/ContractService.java`, `Contract.java`, `M/payments/MealSettlement.java`, `PaymentService.java`; create `T/contracts/SettlementServiceIT.java`; migration suffix `settlement_audit_and_reopen` nếu thiếu persisted audit                                                                                                         |

### Task D1: Confirmed Addenda Without Rewriting the Original

**Interfaces:** `ContractService.previewAddendum(UUID, AddendumInput): AddendumView`,
`createAddendum(UUID, UUID, AddendumInput): AddendumView`,
`addenda(UUID, UUID, AddendumStatus, PageQuery): PageResponse<AddendumView>`,
`addendum(UUID): AddendumView`, `confirmAddendum(UUID, OnlineConfirmation): AddendumView`,
`paperAddendum(UUID, PaperConfirmation): AddendumView`, `cancelAddendum(UUID): AddendumView`.
Consumes MealPricing, ResourceCapacityGuard/Availability và payment allocations C6.

- [x] **Step 1 — Write failing IT.** `AddendumServiceIT`:
      `dishReplacementAtFiveDaysAllowedButLaterRejected`,
      `tableChangeAtThreeDaysAllowedButLaterRejected`,
      `cumulativeReductionUsesOriginalSignedTables`,
      `fourTableIncreaseNeedsHalfOfIncreaseDeposit`,
      `onlyOneOpenAddendumPerMeal`, `confirmationWithoutExtraDepositDoesNotApply`,
      `paymentThenConfirmationAndReverseApplyOnce`, `capacityLostBeforeApplyRollsBack`,
      `originalDocumentAndUnchangedDishPricesRemainImmutable`.
      Original20 tables → maximum cumulative reduction3; after reducing2, only1 further.
      Increase3 → no threshold-triggered extra cọc; increase4/value4.000.000đ → extra2.000.000đ.
- [x] **Step 2 — Verify red.** Run focused `AddendumServiceIT`; expected 501/missing persistence.
- [x] **Step 3 — Implement.** Store before/after content+version, baseline original tables,
      one-open constraint, reasons/actors and immutable confirmations. Agreed new dish price
      accepted only from permitted consultant command; unchanged prices come from current agreement.
      At apply, recheck version/confirmation/deposit/capacity under C4 locks and atomically
      change working meal, holds and obligations. Cancel pending addendum releases only its
      temporary effects, never original contract holds or confirmed history.
- [x] **Step 4 — Verify.** DB concurrency tests use two independent confirmations/
      deposits; assert one applied effect and unchanged original snapshot. All gates parent.
- [x] **Step 5 — Review and commit.** `feat(backend): apply confirmed and funded contract addenda atomically`.

**Acceptance checkpoint (2026-12-20):** D1 qua 449 unit tests, 209 integration tests không skip
(gồm real storage smoke), 14 API-review tests; PMD zero, 552 Java files sạch formatting.
Chín ca ban đầu được chạy RED 501 trước implementation. Các ca bổ sung kiểm tra giấy ký,
ownership, tiền thực nhận và concurrency không được ghi nhận là initial test-first RED.
Các regression capacity trước lập, trạng thái trước xác nhận, replay đã áp dụng, thu tiền sau mất
capacity và phân bổ SePay được quan sát RED rồi GREEN. Ba ca `AddendumConcurrencyIT` dùng
transaction độc lập đã commit, bắt được lỗi so sánh decimal scale sau reload và xác minh sửa lỗi.
V23/V24 lưu version/replay, mốc thu ròng bổ sung và lý do chưa áp dụng; không sửa migration đã chạy.
Author self-review theo yêu cầu không subagent. C7 vẫn thiếu actual SePay Test mode acceptance.
Hoàn tất thay đổi D1 hiện tại rồi dừng; chưa bắt đầu D2.

### Task D2: Cancellation and No-show With Explicit Preview Semantics

**Gate resolved:** Owner đã chọn hủy một bước khi chưa thu tiền; paid preview có hiệu lực 15 phút,
thay đổi nghĩa vụ/thu/hoàn/trạng thái phải tạo preview mới; đơn chưa có hợp đồng chỉ rút toàn bộ.
Đã cập nhật BR10, UC-HD-06 và DTO trước implementation. Business decision IDs khác task IDs.

**Interfaces:** `ContractService.requestCancellation(UUID, UUID, CancellationInput): CancellationView`,
`cancellations(UUID, PageQuery): PageResponse<CancellationView>`,
`confirmCancellation(UUID, UUID): CancellationView`,
`noShow(UUID, UUID, NoShowInput): MealCancellationView`.
New `CancellationPolicy.calculate(UUID mealId, CancellationFacts, BusinessSettingsView): MealCancellationView`.
`CancellationFacts` carries requestedAt, startsAt, requiredDeposit, remainingAllocatedPaid,
noShow, agreedAdditionalCharge and agreementNotes; no service/repository dependency.

- [x] **Step 1 — Write failing policy tests.** `CancellationPolicyTest` pins ≥30d100%,
      ≥15d50%, below15d/no-show0%, processing fee0. Required2.000.000đ, paid3.000.000đ
      gives refundable3.000.000đ /2.000.000đ /1.000.000đ at the three tiers.
      Required2.000.000đ, paid1.000.000đ uses basis1.000.000đ, not required2.000.000đ.
      Test exact boundary instants, remaining paid after earlier refunds and no double count
      of agreed no-show charges.
- [x] **Step 2 — Write failing IT.** `CancellationServiceIT`: full pending withdrawal without
      contract/deposit, D3-selected partial behavior, D1-selected confirmation behavior,
      D2-selected stale/expired/changed-payment preview behavior; reject serving/completed meals.
      `cancellationOfOneMealDoesNotChangeAnother`, `sameKeyDifferentPayloadConflicts`,
      `cancellationReleasesUnissuedHoldsAndAssignmentsButKeepsIssuedCountAndCleaning`.
      Tests must name exact owner-chosen durations/version checks after gate; no generic “handles stale”.
- [x] **Step 3 — Verify red.** Run `CancellationPolicyTest` then `CancellationServiceIT`.
      Expected 501/missing calculations, not a test written to an unapproved interpretation.
- [x] **Step 4 — Implement.** Persist request, requestedAt, calculation/version dependencies,
      expiry/recalculation policy from decision and confirmation audit. Compute per meal, preserve
      successful payments, apply cancellation/resource/assignment effects once under C4 protocol.
      No-show uses same retained-obligation model and allowed agreed charge, not duplicated food charge.
- [x] **Step 5 — Verify.** Focused unit/DB/API tests + three gates.
- [x] **Step 6 — Review and commit.** `feat(backend): implement auditable meal cancellation and no-show`.

**Acceptance checkpoint (2026-12-20):** 451 unit tests, 218 integration tests không skip
(gồm real storage smoke), 14 API-review tests; cả ba parent gates pass, PMD zero,
567 Java files sạch formatting. Policy được quan sát compile RED do thiếu types,
bốn workflow cases RED 501 trước implementation. Các ca bổ sung về scope, no-show,
pending withdrawal, issued equipment và race được thêm sau implementation, không ghi nhận
là initial test-first RED. Race xác nhận dùng hai transaction độc lập; kiểm đếm sau hủy
giữ bữa CANCELLED và cleaning window. Self-review trực tiếp theo yêu cầu không subagent.

### Task D3: Refund Ledger and Refund Due

**Interfaces:** `PaymentService.refund(UUID, UUID, RefundInput): PaymentView`,
`refundDue(UUID, PageQuery): PageResponse<RefundDueView>`.
Consumes D2 retained obligations, C6 allocations and B3 completed refund-evidence attachments.

- [x] **Step 1 — Write failing IT.** `RefundServiceIT`:
      `refundAllocationsMustSumAndStayInContract`, `refundCannotExceedCurrentDue`,
      `refundRequiresCorrectPurposeEvidence`, `sameKeyDoesNotRefundTwice`,
      `sameKeyDifferentAmountConflicts`, `concurrentRefundsCannotOverRefund`,
      `latePaymentIncreasesRefundDueForCancelledMeal`.
      Paid3.000.000đ, retained1.000.000đ → due2.000.000đ;
      after refund500.000đ → due1.500.000đ. Stranger cannot list due or read evidence metadata.
- [x] **Step 2 — Verify red.** Run focused `RefundServiceIT`; expected 501.
- [x] **Step 3 — Implement.** Lock current contract/meal money state, reread successful
      allocations/refunds, validate evidence and immutable recorded actor/reference/time.
      Persist refund and allocations atomically, re-evaluate settlement obligations without
      altering original receipt or deleting historical transaction.
- [x] **Step 4 — Verify.** Focused IT with independent transactions and all gates.
- [x] **Step 5 — Review and commit.** `feat(backend): record idempotent refunds against current obligations`.

**Acceptance checkpoint (2026-12-20):** 451 unit tests, 226 integration tests không skip
(gồm real storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 576 Java files sạch.
Bảy refund IT được chạy RED trước implementation; race hoàn vượt dùng hai transaction đã commit
trong `RefundConcurrencyIT`, bổ sung sau implementation, không ghi nhận là initial RED.
Số phải hoàn tính lại từ ledger và nghĩa vụ hiện hành; giảm giá trị bữa chưa quyết toán không
tự mở quyền hoàn, trừ hủy/hết hạn hoặc khoản phải hoàn đã ghi. D6 vẫn sở hữu đóng/mở lại quyết toán.
Self-review trực tiếp theo yêu cầu không subagent; không còn Critical/Important finding.

### Task D4: Named Staff Assignments and Rest Constraints

**Interfaces:** `StaffingService.assignments(AssignmentFilter, PageQuery): PageResponse<AssignmentView>`,
`assign(UUID, UUID, AssignmentInput): AssignmentView`,
`updateAssignment(UUID, AssignmentInput): AssignmentView`, `removeAssignment(UUID): void`.
Consumes B2 profiles, C4 capacity/lock protocol; removal means audited cancellation, not history deletion.

- [x] **Step 1 — Write failing IT.** `StaffAssignmentIT`:
      `inactiveStaffCannotBeAssigned`, `simultaneousAssignmentsDoNotOverlap`,
      `arrivalIsAtLeastThreeHoursBeforeService`, `twelveHoursPerDayAllowedButMoreRejected`,
      `eightHoursRestAllowedButLessRejected`, `overnightShiftSplitsAtVietnamMidnight`,
      `updatingAssignmentExcludesItselfFromOverlapCheck`, `removalRetainsAudit`,
      `suggestedHeadcountIsNotHardMinimum`.
      Two competing meal assignments for one person must yield one success; 7h59m gap rejects,
      exactly8h accepts. Task must check previous **and next** shift when inserting in the middle.
- [x] **Step 2 — Verify red.** Focused `StaffAssignmentIT`; expected 501.
- [x] **Step 3 — Implement.** Active/position/time validation, planned vs named distinction,
      per-day actual overlap duration and rest using VN boundaries. Serialize same-person changes,
      acquire Staff locks per C4 protocol, keep assignments cancelled after meal cancellation.
      Do not turn staffing suggestions into payroll/attendance or mandatory minimum.
- [x] **Step 4 — Verify.** Focused IT, `ResourceAvailabilityIT`, all gates.
- [x] **Step 5 — Review and commit.** `feat(backend): enforce staffing assignment and rest constraints`.

**Acceptance checkpoint (2026-12-20):** 451 unit tests, 239 integration tests không skip
(gồm real storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 586 Java files sạch.
Chín IT ban đầu đã RED 501 trước implementation. Kiểm tra giữ nhân sự chưa định danh đã
RED trước khi thêm post-write validation; các ca replay, quyền, rest phía sau và committed
assignment race bổ sung sau implementation không được ghi nhận là RED ban đầu.
Self-review trực tiếp theo yêu cầu không dùng subagent. Xóa phân công giữ CANCELLED/audit;
không tự đặt thêm điều kiện giờ kết thúc phải bao trọn bữa ngoài contract hiện có.

### Task D5: Service Progress and Physical Equipment Workflow

**Gate resolved:** Người dùng chọn sửa cùng phiếu: mỗi bữa vẫn chỉ có một issue identity,
phiếu nháp bị hủy được thay bằng revision nháp mới, lưu nguyên lịch sử nội dung/actor/thời điểm
của revision đã hủy. Không tạo phiếu xuất vật lý thứ hai hoặc xóa lịch sử hủy.

**Interfaces:** `StaffingService.progress(UUID, UUID, ProgressInput): MealProgressView`;
existing equipment `draft(UUID, IssueInput): IssueView`, `issue(UUID, UUID): IssueView`,
`cancelDraft(UUID, UUID): IssueView`, `count(UUID, UUID, CountInput): CountView`,
`handleDamage(UUID, UUID, DamageHandlingInput): DamageHandlingView`.
Keep A3 facade/collaborator mapping, same HTTP contract.

- [x] **Step 1 — Write failing integration workflow tests.** `MealProgressIT`:
      confirmed→PREPARING→SERVING; finish with issue→AWAITING_COUNT, without issue→AWAITING_SETTLEMENT;
      cannot skip/backtrack or start service before contract active; every change stores actor/time.
      `EquipmentWorkflowIT`: reservation from real C5 order, issue decrement once, good returns ready,
      damaged stays damaged, missing reduces owned, cleaning hold persists after count.
- [x] **Step 2 — Pin financial/stock boundaries.** Exactly1 lost/damaged out of100 issued:
      customer compensation0. Two lost/damaged out of100: selected customer quantities may be
      charged in full at snapshot price, no extra one-unit deduction. Reject selected quantity
      above lost/damaged. Assert issued = good+damaged+missing and owned conservation.
      Add `concurrentCountsApplyOnce`, `failureAfterCountWriteRollsBackStockAndCompensation`,
      `cancelledMealWithIssuedEquipmentStillNeedsCount`.
- [x] **Step 3 — Verify red.** Focused `MealProgressIT,EquipmentWorkflowIT`.
      Existing equipment unit/IT may already pass; failure must come from missing real workflow
      or proven invariant defect, not artificial rewrite.
- [x] **Step 4 — Implement.** Add progress transitions and wire existing issue/count to
      guarded real reservations. Recheck ready stock on issue; preserve at-most-one issue/count
      constraints, terminal history, compensation snapshot and explicit restore/dispose actions.
      Implement draft replacement only according to recorded gate, with matching schema if needed.
- [x] **Step 5 — Verify.** Focused workflow/race tests + three gates.
- [x] **Step 6 — Review and commit.** `feat(backend): connect service progress to equipment issue and recovery`.

**Acceptance checkpoint (2026-12-20):** 451 unit tests, 248 integration tests không skip
(gồm real storage smoke), 14 API-review tests; cả ba parent gates pass, PMD zero,
594 Java files sạch formatting. Bốn ca workflow ban đầu được quan sát RED trước implementation.
Các ca compensation, replay, race và rollback bổ sung sau đó không được ghi nhận là initial RED.
`EquipmentCountConcurrencyIT` dùng các transaction độc lập cho concurrent count; failure injection
xác nhận rollback cả count và stock. Ca guard-order được quan sát RED rồi GREEN sau khi draft/cancel
lấy capacity guard trước meal/issue lock. `CancellationServiceIT` hiện có chứng minh bữa hủy đã xuất
vẫn count, giữ cleaning và không chuyển thành COMPLETED. Revision mới cùng issue identity giữ nguyên
nội dung/actor của bản CANCELLED, không tạo physical issue thứ hai. Self-review trực tiếp theo yêu cầu
không dùng agent. Dừng sau D5 theo yêu cầu người dùng, không bắt đầu D6; C7 actual Test mode còn pending.

### Task D6: Settlement, Reopen and Terminal Aggregation

**Gate resolved:** Người dùng chọn D8: hợp đồng hủy toàn bộ giữ CANCELLED sau khi cân bằng;
hợp đồng có bữa phục vụ chỉ COMPLETED khi mọi bữa terminal và mọi quyết toán đóng.

**Interfaces:** `ContractService.settlement(UUID): SettlementView`,
`close(UUID, UUID): SettlementView`; payment receipt/refund calls reconciliation within
their transaction after successful ledger changes. Keep orchestration outside generic entity callbacks.

- [x] **Step 1 — Write failing IT.** `SettlementServiceIT`:
      `servedBalanceIncludesCompensationAndRefunds`, `cancelledUsesRetainedNotServiceValue`,
      `cannotCloseWithBalanceOrUncountedIssue`, `cancelledZeroBalanceAutoClosesButRemainsCancelled`,
      `lateFundsReopenClosedSettlement`, `contractClosesOnlyWhenEveryMealTerminalAndBalanced`,
      `replayDoesNotOverwriteOriginalCloseAudit`.
      Pin exact arithmetic:

  ```java
  // Served: obligation10m + compensation100k − paid10.5m + refund0.
  assertEquals(0, served.balance().compareTo(new BigDecimal("-400000")));
  // Cancelled: retained2m − paid3m + refunded1m.
  assertEquals(0, cancelled.balance().compareTo(BigDecimal.ZERO));
  ```

  Negative balance is outstanding refund, not permission to close with unresolved money.

- [x] **Step 2 — Verify red.** Focused `SettlementServiceIT`, commit observations after errors.
- [x] **Step 3 — Implement.** Derive from successful money ledger/current agreed obligation;
      use compensation from count, no deferred-debt path. Record close/reopen actor/time/cause.
      Re-evaluate on late receipts/refunds/count completion; preserve cancelled meal status.
      Apply D8 terminal contract semantics only when all meals terminal and balanced.
- [x] **Step 4 — Verify.** Full served and cancellation-after-issue HTTP workflows,
      focused concurrency/replay tests and all gates.
- [x] **Step 5 — Review and commit.** `feat(backend): reconcile settlements and terminal contract states`.

**Verification checkpoint:** Sáu `SettlementServiceIT` ban đầu được quan sát RED 501 trước
implementation; lần lỗi kết nối PostgreSQL trước đó không được tính là behavior RED.
Ca served compensation/refund đặt trong `SettlementWorkflowIT` qua controller thật và các
command thật; auth dùng actor/security fixture, không ghi nhận là bằng chứng bearer mới.
Các ca workflow, ownership và hai race committed transactions được thêm sau implementation,
không được ghi nhận là initial test-first RED. Regression expired-unserved tính nhầm giá trị
phục vụ được quan sát RED rồi sửa GREEN. Full integration hiện qua 451 unit tests và 260 IT
không skip (gồm real storage smoke), PMD zero và 605 Java files sạch formatting;
14 API-review tests và backend-check đều pass. Self-review trực tiếp theo yêu cầu không dùng
agent; không còn Critical/Important findings. Actual SePay Test mode vẫn pending.
