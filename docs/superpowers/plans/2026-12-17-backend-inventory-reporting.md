# Backend Inventory and Reporting Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Nối kho tháng với bữa phục vụ thật, hoàn thiện đánh giá/báo cáo và bàn giao local có evidence.

**Architecture:** Giữ inventory ledger/closing đã có, bổ sung query/invariant còn thiếu thay vì viết lại.
Reports là read models từ obligations, successful money transactions, served meals và stock history;
không lấy một con số cash để thay mọi loại doanh thu.

**Tech Stack:** Existing Java/Spring/PostgreSQL stack, workflow/persistence từ các plan trước.

**Spec:** `docs/superpowers/specs/2026-12-17-backend-completion-design.md`, P8–P9.

## Global Constraints

Kế thừa [parent plan](2026-12-17-backend-completion.md#global-constraints).
Không xuất nguyên liệu từng bữa; weighted average theo tháng VN.
Zero dish revenue hoặc kỳ chưa chốt → actual food cost undefined, không0.
Không gọi ingredient margin là net profit, không xuất PDF/Excel.

## Review Focus

- Bữa đã phục vụ nhưng chưa quyết toán vẫn vào đúng tháng phục vụ.
- Reopen source period làm mất hiệu lực dữ liệu phụ thuộc, không để stale closed reports.
- Scheduled/manual price proposals cùng anchor và chỉ một batch tháng.
- Báo cáo nhiều dòng join không nhân đôi payment/compensation.
- Người có union roles thấy đúng hợp các block, không nhận raw data của role khác.

---

## File Map

| Task | Files và trách nhiệm                                                                                                                                                                                                                                                                                                 |
| ---- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| E1   | Modify `M/inventory/InventoryClosingService.java`, `InventoryPeriodService.java`, `IngredientPurchaseService.java`, `PriceProposalService.java`, `InventoryLedger.java`, `M/booking/MealRepository.java`; tests `T/inventory/InventoryServiceIT.java`, `InventoryConcurrencyIT.java`, new `InventoryWorkflowIT.java` |
| E2   | Modify `M/settings/SettingsService.java`, `SettingsDtos.java`, `BusinessSettings.java`, `BusinessSettingsRepository.java`, `M/inventory/InventoryPeriodService.java`; create `T/settings/TargetFoodCostAcceptanceIT.java`; new provenance/effective-setting persistence chỉ nếu D4 yêu cầu                           |
| E3   | Modify `M/reporting/ReportingService.java`, `Review.java`, `ReviewRepository.java`; create `T/reporting/ReviewServiceIT.java`; migration suffix `review_actor_and_replay` nếu schema còn thiếu                                                                                                                       |
| E4   | Modify `M/reporting/ReportingService.java`, `ReportingDtos.java`, create `M/reporting/ReportingQueries.java`, `T/reporting/ReportingServiceIT.java`, `ReportingAuthorizationIT.java`; repository projections trong feature sở hữu dữ liệu nếu cần                                                                    |
| E5   | Create `T/workflow/BackendCompletionIT.java`, `BackendWorkflowFixture.java`; modify `backend/README.md`, `ARCHITECTURE.md`, `AUTHENTICATION.md`, relevant `AGENTS.md`; update parent evidence checklist                                                                                                              |

### Task E1: Inventory Close/Reopen Against Served Meals

**Interfaces:** existing `InventoryClosingService.close(String, UUID): InventoryPeriodView`,
`returnToCount(String, CountReturnInput): InventoryPeriodView`,
`reopen(String, UUID, PeriodReopenInput): PeriodReopenView`;
`InventoryPeriodService.targetFoodCostSuggestion(String): TargetFoodCostSuggestionView`;
`PriceProposalService.ensureCurrent(PriceProposalSource): PriceProposalBatchView`,
`decision(UUID, UUID, PriceDecisionInput): PriceProposalLineView`.
No new per-meal inventory allocation service.

- [x] **Step 1 — Write workflow tests.** `InventoryWorkflowIT`:
      `servedRevenueUsesVietnamStartMonthNotPaymentMonth`,
      `awaitingCountAndSettlementMealsAreServedRevenue`,
      `unfinishedMealOrMissingPriceBlocksClose`, `zeroDishRevenueRemainsUndefined`,
      `receiptEditInvalidatesSubmittedCount`, `countCannotExceedOpeningPlusPurchases`,
      `zeroAvailabilityCannotHavePositiveClosingStock`.
      Two-month fixture: opening10units@10000 + purchases10@20000, closing5 →
      average15000, consumption225000. Dish revenue900000 → actual0.25,
      ingredient profit675000. Cash receipt dates khác không đổi các số này.
- [x] **Step 2 — Pin concurrency and reopen.** In `InventoryConcurrencyIT`, add missing:
      `closeCompetesSafelyWithReceiptEdit`, `onlyLatestClosedPeriodCanReopen`,
      `reopenInvalidatesLaterDraftOpeningAndSubmittedCount`,
      `scheduledAndManualProposalUseSameMonthAnchorAndOneBatch`.
      Proposal window =30 ngày trước đầu tháng, ba đoạn10 ngày với trọng số1.5/1.5/2;
      không có purchase không suy giá0. Accept ingredient price không tự sửa dish selling price.
- [x] **Step 3 — Verify red/baseline.** Run focused inventory tests. Preserve existing green
      logic; report missing seam/defect that makes new workflow test fail before changing production.
- [x] **Step 4 — Implement only gaps.** Use immutable meal pricing/current confirmed obligations
      appropriate to served dish revenue; include AWAITING_COUNT/AWAITING_SETTLEMENT/COMPLETED,
      exclude cancelled service value. Lock periods theo tháng tăng dần; same lock protocol
      for purchase edit/count/close/reopen. Reopen retains reason/actor/time and invalidates
      dependent drafts; retain closing snapshots in audit rather than silently losing evidence.
      Nếu close đua với meal transitions/pricing changes, serialize/recheck source dữ liệu
      trong transaction; không chỉ lock period rồi giả định meal source bất biến.
- [x] **Step 5 — Verify.** Focused workflow/concurrency tests + all three gates.
- [x] **Step 6 — Review and commit.** `feat(backend): reconcile monthly inventory with served meal revenue`.

**Acceptance checkpoint (2026-12-20):** 451 unit tests, 269 integration tests không skip
(gồm real storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 607 Java files sạch.
Workflow thật đặt giờ bắt đầu ở ranh giới UTC/tháng Việt Nam, thu tiền tháng trước; doanh thu
gồm cả AWAITING_COUNT và AWAITING_SETTLEMENT. Các ca receipt invalidation/proposal
giữ ở `InventoryServiceIT` và `InventoryConcurrencyIT`, không nhân đôi test chỉ để đổi tên.
Baseline workflow chỉ lỗi thiếu closing evidence; regression guard được quan sát RED trước fix.
Các ca latest-only reopen, zero revenue, count bounds và close/edit race bổ sung sau implementation,
không ghi nhận là initial test-first RED. Reopen lưu snapshot trước khi xóa giá trị làm việc.
Self-review trực tiếp theo yêu cầu không dùng agent. D4 được người dùng chốt ở E2 bên dưới.

### Task E2: Explicit Food-cost Target Acceptance

**Gate resolved:** người dùng chọn hiệu lực ngay; lưu nguồn/giá trị/người/thời điểm,
mở lại nguồn đánh dấu provenance lỗi thời nhưng không rollback mục tiêu. Không có scheduler.

**Interfaces:** existing suggestion getter giữ nguyên. Planned internal command
`SettingsService.acceptFoodCostSuggestion(String month, UUID key): TargetFoodCostAcceptanceView`;
new DTO chứa id, sourceMonth, targetFoodCost, effectiveAt, acceptedById, sourceCloseKey,
sourceOutdated. HTTP: manager-only `POST /business-settings/food-cost-acceptances/{month}`
với Idempotency-Key và `GET /business-settings/food-cost-acceptances/{id}` để đọc provenance.
Chỉ tạo bản settings mới khác target; giữ các tham số khác và snapshot đã phát hành.

- [x] **Step 1 — Record D4 and exact expectations.** Update BR06/UC-DM-07/system parameters,
      Settings DTO/OpenAPI và this task với mapping đã chọn. Chỉ thêm scheduled-setting state
      nếu quyết định là future effective; không xây scheduler để giải quyết nhánh immediate.
- [x] **Step 2 — Write failing IT.** `TargetFoodCostAcceptanceIT`:
      `undefinedActualCannotBecomeTarget`, `unclosedPeriodCannotBeAccepted`,
      `acceptanceRecordsSourceActorAndEffectiveAt`, `replayDoesNotCreateSecondAcceptance`,
      `sourceReopenFollowsAgreedInvalidationRule`, `oldIssuedPricingIsUnchanged`.
      Source actual0.25 → target0.25 tại thời điểm D4 chọn; before/at effective instant
      trả đúng target theo quyết định, không test bằng wall-clock sleep.
- [x] **Step 3 — Verify red.** Focused `TargetFoodCostAcceptanceIT`; expected missing command/provenance.
- [x] **Step 4 — Implement.** Snapshot source closed-period version, target/effectiveAt and actor;
      use period/settings lock order thống nhất với E1. Race reopen/accept cannot accept stale
      closed value as if still valid. Preserve historical applied values under D4, never zero fallback.
- [x] **Step 5 — Verify.** Focused IT, E1 reopen tests và parent gates.
- [x] **Step 6 — Review and commit.** `feat(backend): apply approved food-cost target acceptance semantics`.

**Acceptance checkpoint (2026-12-20):** 451 unit tests, 281 integration tests không skip
(gồm real storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 612 Java files sạch.
Ban đầu quan sát compile RED vì thiếu command/DTO; regression nguồn managed cũ và HTTP 500
được quan sát runtime RED rồi GREEN. HTTP fixture và committed races bổ sung sau implementation,
không được ghi nhận là initial test-first RED hay bằng chứng bearer chain mới.
Replay không ghi đè chỉnh tay sau đó; nguồn mở lại chỉ lỗi thời, không hoàn tác giá trị đã áp dụng.
Self-review trực tiếp theo yêu cầu không dùng agent; actual SePay Test mode vẫn pending.

### Task E3: One Internal Review per Completed Meal

**Interfaces:** `ReportingService.review(UUID, UUID, ReviewInput): ReviewView`,
`reviewDetail(UUID): ReviewView`, `reviews(ReviewFilter, PageQuery): PageResponse<ReviewView>`.
Customer relationship from order owner; `enteredById` is actual authenticated actor.

- [x] **Step 1 — Write failing IT.** `ReviewServiceIT`:
      `onlyCompletedMealCanBeReviewed`, `ownerAndConsultantCanRecordWithActualActor`,
      `strangerCannotRecordOrRead`, `ratingMustBeOneThroughFive`,
      `concurrentReviewsCreateOneRow`, `sameKeyDifferentRatingConflicts`,
      `reviewNotExposedAsPublicMarketingContent`.
      Assert owner Customer ID and consultant enteredBy ID differ correctly for entered-on-behalf.
- [x] **Step 2 — Verify red.** Focused `ReviewServiceIT`; expected501.
- [x] **Step 3 — Implement.** Unique meal constraint plus scoped replay payload; permission
      checks before read/write, completed status checked under lock. No edit/delete endpoint
      or public testimonial publishing without spec change. Preserve Vietnamese comments as data.
- [x] **Step 4 — Verify.** Focused IT + API-review/integration/default gates.
- [x] **Step 5 — Review and commit.** `feat(backend): record scoped completed-meal reviews`.

**Acceptance checkpoint (2026-12-21):** 451 unit tests, 290 integration tests không skip
(gồm real storage smoke), 14 API-review tests; cả ba gates pass, PMD zero, 620 Java files sạch.
Sáu ca đầu quan sát runtime RED 501 trước code; pagination và hai committed races bổ sung sau
implementation, không được ghi nhận là initial RED. Khách và tư vấn nhập qua cùng service nhưng
Customer sở hữu và actor nhập thực tế lưu riêng; không có sửa/xóa hay public feed.
Self-review trực tiếp theo yêu cầu không dùng agent; actual SePay Test mode vẫn pending.

### Task E4: Permission-scoped Dashboard and Reconciled Reports

**Interfaces:**

- `ReportingService.dashboard(LocalDate, LocalDate): DashboardView`.
- `dashboardItems(DashboardBlock, LocalDate, LocalDate, PageQuery): PageResponse<DashboardItem>`.
- `revenue(RevenueFilter, PageQuery): RevenueReportView`.
- `foodCost(String, String, PageQuery): PageResponse<FoodCostRow>`.
- `bookingStatistics(LocalDate, LocalDate, String): BookingStatisticsView`.
- `equipment(EquipmentReportFilter, PageQuery): PageResponse<EquipmentReportRow>`.
- Query/filter records theo A4; `ReportingQueries` trả DTO/read projections, không entities.

- [x] **Step 1 — Write failing aggregate tests.** `ReportingServiceIT` seeded with served/
      cancelled meals, addendum, compensation, successful/pending receipts and partial refund:
      `serviceRevenueNotCashReceipts`, `retainedCancellationMoneyNotDishRevenue`,
      `joinsDoNotMultiplyAllocations`, `monthlyFoodCostOnlyForClosedPeriods`,
      `zeroMealsHasUndefinedCancellationRate`, `equipmentBalancesReconcileWithActions`.
      Use E1 known monthly numbers; two allocations for one transaction do not double its payments total.
      Date ranges/groupBy DAY/MONTH and eventType free text filter preserve VN service date semantics.
- [x] **Step 2 — Write authorization tests.** `ReportingAuthorizationIT`:
      each role sees only its allowed DashboardBlock/count/item set; unauthorized block request
      denied before query; union-role user sees union once, not all blocks. Test raw item lists,
      aggregate counts và filter results, không chỉ HTTP200/403.
- [x] **Step 3 — Verify red.** Focused two IT classes; expected501.
- [x] **Step 4 — Implement.** Feature-owned aggregate queries with pre-aggregation to avoid
      join multiplication, allowlisted sorting and bounded paging. Use served snapshots and money
      ledgers for distinct columns; undefined actual food cost/rates remain null.
      Financial total vs paginated rows: totals cover full filtered set, not page only.
      Dashboard expiry/alerts use current effective state C4, không stale hold counts.
- [x] **Step 5 — Verify.** Focused DB/API tests and all gates.
- [x] **Step 6 — Review and commit.** `feat(backend): deliver permission-scoped operational and financial reports`.

**Acceptance checkpoint (2026-12-21):** 451 unit tests, 303 integration tests không skip
(gồm real storage smoke), 14 API-review tests; ba gates pass, PMD zero, 630 Java files sạch.
Tám IT ban đầu được quan sát RED 501 trước implementation; các ca bổ sung không được ghi nhận
là initial test-first. Regression dashboard bỏ sót bữa chưa đủ cọc khi tổng hợp đồng đã thu đủ
được quan sát RED rồi GREEN; SQL giữ cùng quy tắc phân bổ nguyên đồng và thứ tự UUID với activation.
Self-review trực tiếp theo yêu cầu không dùng agent. Actual SePay Test mode vẫn pending;
E5 còn phải hoàn thiện bằng chứng hành trình và handoff.

### Task E5: Repeatable Local Completion Evidence and Handoff

**Interfaces:** test-only fixture consumes public HTTP workflows and safe seed/admin tooling,
produces scenario IDs and expected ledger/stock/report values. It must not create an alternative
unprotected endpoint or fake successful provider notification.

- [x] **Step 1 — Write complete workflow acceptance.** `BackendCompletionIT`:
      `multiMealServedJourneyReconcilesAllLedgers`,
      `addendumAndPartialCancellationJourneyReconciles`,
      `expiredContractLateFundsRequireRefundNotCapacity`,
      `cancelledAfterIssueStillCountsAndSettles`,
      `twoMonthCloseReopenAndReportsRemainConsistent`.
      Fixture builds isolated users/catalog/stock/Staff; timestamps via controlled Clock.
      Use real API operations for transitions, not SQL changing meal state to skip missing workflows.
- [x] **Step 2 — Run acceptance before handoff changes.** Focused `BackendCompletionIT`;
      failures identify feature owner and are fixed there with regression tests. Do not loosen
      report expectations to conceal ledger discrepancies.
- [x] **Step 3 — Write runbook.** Update README local startup, manager provisioning,
      JWT/rate/storage/provider env names without values, separate test DB, test/cleanup commands,
      smoke fixture and public-bucket risk. Update architecture/authentication/AGENTS statuses
      to implemented-and-verified only where evidence exists. Do not claim production readiness.
- [x] **Step 4 — Verify final evidence.** All three parent gates plus actual storage smoke
      B3 and provider sandbox C7 when their code/environment changed. Each selected smoke must
      run, not skip. Confirm all38UC rows and decision gates, no real service stub left in accepted
      scope; intentional `Review*` stubs remain.
- [x] **Step 5 — Review, record and commit.** Record actual commands/test counts/results and
      environment limitations, stage only source/tests/docs intended. Backend commit:
      `test(backend): verify complete local catering workflows`; docs commit:
      `docs(docs): document verified local backend completion`.
      Follow branch-finishing workflow only after gates are genuinely green and user chooses integration.

**E5 local acceptance 2026-12-21:** Năm `BackendCompletionIT` journey qua HTTP với bearer thật,
fixture riêng và Clock điều khiển được. Chỉ seed manager ban đầu; không SQL đổi trạng thái để bỏ qua
workflow. Fixture flush/clear giữa request rồi rollback business rows; upload intent độc lập được
dọn đúng object/record do fixture sở hữu. Đây không thay thế các test cạnh tranh dùng transaction
đã commit. Các lỗi setup ban đầu được sửa đúng field/pagination/visibility, không nới expected ledger.
OpenAPI còn mô tả sai future-effective target được test RED rồi sửa về immediate/outdated đã duyệt,
không đổi runtime rule hay JSON contract. Final gates: 451 unit + 308 integration không skip,
real object-storage smoke; 14 API-review; PMD zero và 632 Java files sạch formatting.
Runbook `backend/LOCAL_ACCEPTANCE.md` map đủ 38 UC, xác nhận không có application 501 ngoài Review.
C7 local adapter không thay thế actual SePay Test mode: UC-HD-03 vẫn pending provider acceptance.
Review trực tiếp bởi tác giả theo yêu cầu không agent; không tạo worktree, push/merge hoặc mở callback.
