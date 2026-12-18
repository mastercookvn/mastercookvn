# Backend Operational Inputs Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Cung cấp settings, staff profiles và attachment thật cho toàn bộ workflow sau.

**Architecture:** Feature services sở hữu validation và quyền. Settings có effective time và audit; attachment lưu object key/metadata, URL được dẫn xuất. Không liên kết việc tạo Staff với tạo Account.

**Tech Stack:** Existing Java/Spring/PostgreSQL stack; object storage S3-compatible hiện có, chọn client sau dependency review.

**Spec:** `docs/superpowers/specs/2026-12-17-backend-completion-design.md`, P2/D9.

## Global Constraints

Kế thừa [parent plan](2026-12-17-backend-completion.md#global-constraints).
TS01–TS27 giữ nguyên định danh; tỷ lệ lễ mặc định `0.10`/`0.20`, không âm.
Public bucket là scope đã chấp nhận, kể cả bản ký/chứng từ; không tự đổi private.

## Review Focus

- Save settings không sửa snapshot hoặc tự ghi actual food cost vào target.
- Effective settings phải nhất quán trong một phép tính nhiều bữa.
- Staff position không phải account role; phone/name không được suy quyền.
- Upload retry/key reuse không tạo metadata hoặc object thứ hai.
- Object/DB failure được reconcile hoặc ghi failure có thể xử lý, không che giấu.

---

## File Map

| Task | Files và trách nhiệm                                                                                                                                                                                                                                                                                                                              |
| ---- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| B1   | Modify `M/settings/SettingsService.java`, `SettingsDtos.java`, `BusinessDefaults.java`, `BusinessSettings.java`, `BusinessSettingsRepository.java`, `PricingParameters.java`, `PricingSettings.java`; create `T/settings/SettingsServiceIT.java`, modify `PricingSettingsTest.java`                                                               |
| B1   | Modify `docs/src/specification.md`, `docs/src/business/system-parameters.md`, `docs/src/business/accounts-and-catalog/use-case.md`, `docs/src/business/booking/use-case.md`; migration suffix `holiday_surcharge_settings` trong `R/db/migration/`                                                                                                |
| B2   | Modify `M/staffing/StaffingService.java`, `StaffRepository.java`, `Staff.java`; create `T/staffing/StaffProfileIT.java`                                                                                                                                                                                                                           |
| B3   | Modify `M/attachments/AttachmentService.java`, `Attachment.java`, `AttachmentRepository.java`, `AttachmentUrls.java`; create `M/attachments/ObjectStorage.java`, `LocalObjectStorageConfiguration.java`, `T/attachments/AttachmentServiceIT.java`, `ObjectStorageSmokeIT.java`; migration suffix `attachment_upload_state` nếu state chưa tồn tại |
| B3   | Modify `R/application.properties`, root `compose.yaml`, `backend/README.md`; client implementation đặt cùng `attachments/`, chỉ sau dependency review                                                                                                                                                                                             |

### Task B1: Effective Settings and Holiday Rates

**Status:** Hoàn thành ngày 2026-12-18. `just backend-check`, `-Papi-review verify`
và `-Pintegration-test verify` đều thành công: 431 unit tests, 14 API-review tests,
96 integration tests; PMD và formatting sạch. Dừng sau B1 theo yêu cầu người dùng; B2 chưa bắt đầu.

**Interfaces:**

- Consumes `CurrentAccount` và existing `BusinessSettingsRepository`.
- Produces `SettingsService.policy(): BookingPolicyView`, `settings(): BusinessSettingsView`,
  `update(BusinessSettingsInput): BusinessSettingsView`.
- Add `BigDecimal holidaySurchargeRate`, `BigDecimal tetSurchargeRate` vào
  `BusinessSettingsInput`, public policy và persisted settings; defaults `0.10`, `0.20`.
  Downstream C1 đọc hai accessor cùng một effective settings snapshot.

- [x] **Step 1 — Align the contract.** Ghi D9 vào BR04, booking UC và parameter source:
      fixed solar/lunar list, before-tax food-only base, highest-only, start-date VN,
      không nghỉ bù/tháng nhuận. Thêm `TS28 holidaySurchargeRate` và `TS29 tetSurchargeRate`
      sau TS27, không renumber cũ; mô tả trong Settings DTO English không TS IDs.
      Current target update vẫn theo contract hiện có; không implement D4 bằng suy đoán.
- [x] **Step 2 — Write failing tests.** Trong `SettingsServiceIT`, thêm:
      `defaultsExposeAllParameters`, `managerUpdateRecordsActorAndEffectiveTime`,
      `nonManagerCannotUpdate`, `invalidRangesRollbackWholeUpdate`,
      `oldContractSnapshotSurvivesSettingsChange`, `legacySettingsReceiveHolidayDefaults`.
      Assertions:

  ```java
  assertEquals(0, values.holidaySurchargeRate().compareTo(new BigDecimal("0.10")));
  assertEquals(0, values.tetSurchargeRate().compareTo(new BigDecimal("0.20")));
  ```

  Pin target > 0, min/max deposit trong `[0.5,1]` với min ≤ max, min/max booking days
  hợp lệ và refund tiers không mâu thuẫn; không coi `referenceRadiusKm` là ngưỡng chặn.

- [x] **Step 3 — Verify red.** Chạy focused `SettingsServiceIT`; thêm DTO fields trước khi
      run nếu cần compile, nhưng chưa thêm defaults/behavior. Expected fail vì settings còn 501
      hoặc dữ liệu/defaults chưa có.
- [x] **Step 4 — Implement.** Hoàn thiện ba methods với transactions, role enforcement,
      validation và audit. Migration backfill existing rows bằng `0.10`/`0.20`, constraints không âm.
      Mỗi calculation đọc một effective snapshot; không tạo “settings cache” không invalidation.
- [x] **Step 5 — Verify.** Run `PricingSettingsTest`, `SettingsServiceIT`, API-review và
      các mandatory gates parent. Expected 0 failures/errors, defaults cho old/fresh schema như nhau.
- [x] **Step 6 — Review and commit.** `feat(backend): implement effective business settings`.
      Commit docs riêng nếu cần: `docs(docs): define holiday surcharge policy`.

### Task B2: Independent Staff Profiles

**Interfaces:** `StaffingService.createStaff(StaffInput): StaffView`,
`staffDetail(UUID): StaffView`, `updateStaff(UUID, StaffInput): StaffView`,
`staff(StaffFilter, PageQuery): PageResponse<StaffView>` theo A4 query record thực tế.
Staff luôn có ID độc lập; optional Account link vẫn do account administration sở hữu.

- [x] **Step 1 — Write failing tests.** `StaffProfileIT`:
      `createDoesNotCreateAccount`, `positionDoesNotGrantRole`,
      `inactiveProfileExcludedFromNewCapacity`, `updateRetainsAssignmentHistory`,
      `staffQueriesApplyRoleAndPagination`.
      Assert tạo một Staff làm account count không đổi; người thiếu quyền bị deny;
      đổi phone không đổi Customer hoặc token families.
- [x] **Step 2 — Verify red.** Run focused `StaffProfileIT`; expected 501 từ stub.
- [x] **Step 3 — Implement.** Hoàn thiện bốn methods trên, dùng identity policy khi applicable
      nhưng không thêm uniqueness/account-link rule ngoài spec. Query capacity C4 chỉ lấy active Staff.
      Historical assignments vẫn truy vấn được khi staff inactive.
- [x] **Step 4 — Verify.** Focused IT + full gates theo parent; expected 0 failures/errors.
      Account linking tests A2/A5 vẫn qua.
- [x] **Step 5 — Review and commit.** `feat(backend): implement independent staff profiles`.

**Checkpoint 2026-12-18:** 431 unit tests, 102 integration tests và 14 API-review tests qua;
PMD và formatting qua. Profile tách biệt identity; capacity C4 chỉ dùng active profiles,
assignment queries/replacement D4 chưa triển khai trong B2.

### Task B3: Durable Local Attachment Uploads

**Interfaces:**

- Preserve `AttachmentService.upload(UUID, AttachmentPurpose, Upload): AttachmentView`,
  `attachment(UUID): AttachmentView` và `Upload` streaming input hiện có.
- Create `ObjectStorage.put(String storageKey, Upload upload): void`,
  `delete(String storageKey): void`; implementation không nuốt lỗi.
- `AttachmentView.storageKey()` là key bền vững; `url()` luôn derive từ config,
  không persist public URL hoặc credential.

- [x] **Step 1 — Resolve storage boundary.** Kiểm tra client dependency đã có; tra official/current
      docs trước dùng API mới. Nếu phải thêm dependency thì giải thích và xin phép trước.
      Chốt host endpoint và public endpoint tách biệt, bucket/credentials qua environment.
      Chỉ publish port local cần thiết; không đổi app database/service chưa liên quan.
- [x] **Step 2 — Write failing tests.** `AttachmentServiceIT`:
      `sameKeySameContentReturnsOneAttachment`, `sameKeyDifferentContentConflicts`,
      `purposeAndActorArePartOfReplayScope`, `metadataFailureDoesNotClaimSuccessfulUpload`,
      `objectFailureDoesNotExposeCompletedMetadata`, `nonexistentOrWrongPurposeReferenceRejected`.
      Test key xác định từ upload request và content digest: cùng tên/size nhưng bytes khác
      phải conflict. Không chỉ so originalName/contentType.
- [x] **Step 3 — Verify red.** Focused IT trước implementation; expected 501.
      Dùng recording/failing storage adapter cho failure paths, không gọi đó là smoke evidence thật.
- [x] **Step 4 — Implement durability.** Register upload intent và stable key trước external write,
      với unique actor/key và content digest; finalize metadata chỉ sau object write thành công.
      Persist internal upload state nếu schema chưa có. Retry dùng lại object key, không tạo UUID mới.
      Khi finalize lỗi, trạng thái phải reconcile được; cleanup failure log key/request ID,
      không credential/file bytes. Không giữ DB transaction mở suốt network upload.
      Reference validation kiểm tra completed state, purpose và quyền theo use case sử dụng.
- [x] **Step 5 — Run real smoke.** `ObjectStorageSmokeIT.uploadAndReadBackExactBytes` dùng
      bucket local riêng/test key prefix. Assert bytes/contentType bằng input, public URL truy cập
      được; xóa chỉ test objects task tạo. Ghi rõ required env và command trong README.
      Nếu smoke cần opt-in, gate B3 vẫn phải thực sự chạy nó, không chấp nhận skipped test.
- [x] **Step 6 — Verify.** Focused tests, DB/API-review gates và format/check parent.
      Expected test adapter failure cases qua **và** real object round-trip qua.
- [x] **Step 7 — Review and commit.** `feat(backend): support durable local attachment uploads`.

**B3 acceptance (2026-12-18):** 431 unit tests, 110 integration tests không skip (gồm real
SDK/public-URL smoke), 14 API-review tests; PMD không có finding, 438 Java files đúng format.
Self-review trực tiếp theo yêu cầu không dùng subagent. Bốn test replay/storage được chạy RED
trước implementation; ba test finalization/reference/authorization bổ sung sau implementation.
V15 giữ intent pending khi lỗi để retry cùng key; chưa có retention/cleanup tự động.
