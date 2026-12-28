# API và tính năng FE theo backend

Bản đồ giữa API Spring (`/api/v1`) và frontend: mỗi endpoint thuộc màn hình nào, ai được gọi, FE đã nối chưa. Nguồn là OpenAPI của profile `api-review` và `@ApiAccess` trong các controller, lấy ngày 23/12/2026 (132 endpoint). Mọi operation đều đã có hàm trong `lib/api/*`, trừ webhook `POST /payment-notifications` và hai endpoint đăng nhập demo của profile `api` (`GET /demo/roles`, `POST /demo/session/{role}`; web chỉ đăng nhập thật), khớp method, path và header `Idempotency-Key` với `schema.ts`.

Cập nhật khi backend đổi: chạy backend với `api-review`, chạy `pnpm -F @mastercookvn/web api:types`, rồi sửa các bảng dưới đây cho khớp.

## Quy ước

- **BE: Đã thực thi**: profile `api` chạy thật với Postgres. Từ 23/12/2026 profile `api` đã thực thi mọi nhóm; chỉ profile `api-review` trả 501. Nhóm FE chưa chuyển vẫn đọc `demoStore`.
- **Quyền**: vai trò trong `@ApiAccess`. Quản lý cơ sở (`BRANCH_MANAGER`) luôn được thêm khi endpoint cho bất kỳ vai trò nội bộ nào (`ApiRoles.effectiveRoles`). "Công khai" là không cần đăng nhập.
- **FE**: `Đã nối` khi feature gọi hàm trong `lib/api/*`; `Có hàm, chưa dùng` khi wrapper có sẵn nhưng màn hình còn đọc `demoStore` hoặc chưa cần; `Chưa có hàm` khi `lib/api` chưa có module cho nhóm đó.
- Lệnh cần `Idempotency-Key`: tạo đơn, phiếu nhập nguyên liệu/dụng cụ, xử lý đồ hư, chốt/mở lại kỳ, quyết định giá, thanh toán, hoàn tiền, hợp đồng, upload. FE tạo khóa bằng `newIdempotencyKey()` một lần cho mỗi thao tác và giữ khi thử lại.

## Tổng quan theo nhóm

| Nhóm backend          | Endpoint | BE          | Module FE                         | Màn hình FE                                             | Trạng thái FE                                                                                                                  |
| --------------------- | -------: | ----------- | --------------------------------- | ------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------ |
| 01. Accounts          |       13 | Đã thực thi | `accountTokens.ts`, `accounts.ts` | `/login`, Cài đặt › Tài khoản                           | Đăng nhập, đăng ký, làm mới token, đăng xuất, đổi mật khẩu, quản lý tài khoản đã nối. Tìm khách đặt hộ chưa chuyển booking     |
| 02. Catalog           |       20 | Đã thực thi | `catalog.ts`                      | Storefront, Thực đơn, Nguyên liệu › Danh mục            | Storefront (món, set, danh mục, dịch vụ) và danh mục nguyên liệu đã nối. Màn Thực đơn còn đọc `demoStore`, chuyển cùng booking |
| 03. Business settings |        6 | Đã thực thi | `settings.ts`                     | Cài đặt › Tham số, `/booking`                           | Tham số vận hành đã nối; cài đặt quản lý và `/booking` chưa chuyển                                                             |
| 04. Booking           |       12 | Đã thực thi | `booking.ts`                      | `/booking`, Đơn đặt tiệc, Vận hành bữa                  | Chưa chuyển; hiện chạy bằng `lib/backend`                                                                                      |
| 05. Contracts         |       19 | Đã thực thi | `contracts.ts`                    | Hợp đồng, `/account/contracts`                          | Có hàm, chưa chuyển                                                                                                            |
| 06. Payments          |        7 | Đã thực thi | `payments.ts`                     | Hợp đồng › Thu tiền, Cần hoàn, QR                       | Có hàm, chưa chuyển                                                                                                            |
| 07. Staffing          |        9 | Đã thực thi | `staffing.ts`                     | Nhân sự, Vận hành bữa                                   | Chưa chuyển                                                                                                                    |
| 08. Inventory         |       18 | Đã thực thi | `inventory.ts`                    | Nguyên liệu › Phiếu nhập, Kiểm kê, Chốt kỳ, Đề xuất giá | Đã nối (trừ hai endpoint đọc chi tiết không cần dùng)                                                                          |
| 09. Equipment         |       17 | Đã thực thi | `equipment.ts`                    | Dụng cụ, Vận hành bữa › Xuất dụng cụ, Kiểm đếm          | Tồn kho, nhập mua, đồ hư (kèm lịch sử), danh mục, cảnh báo tồn và số giữ/xuất/kiểm đếm theo bữa đã nối                         |
| 10. Reporting         |        9 | Đã thực thi | `reporting.ts`                    | Tổng quan, Báo cáo                                      | Chưa chuyển                                                                                                                    |
| 11. Attachments       |        2 | Đã thực thi | `attachments.ts`                  | Ảnh món, bản ký giấy                                    | Chưa chuyển                                                                                                                    |

## Tính năng FE theo màn hình

### Storefront (khách hàng)

| Route                            | Tính năng                                                                                          | API                                                                                                                                                                       | Trạng thái                                                |
| -------------------------------- | -------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------- |
| `/`, `/menu`, tìm kiếm đầu trang | Món, set, danh mục đang phục vụ (UC-DT-01)                                                         | `GET /dish-categories`, `/dishes`, `/menu-sets`                                                                                                                           | Đã nối (`useStorefrontCatalog`)                           |
| `/services`, tìm kiếm đầu trang  | Dịch vụ đi kèm                                                                                     | `GET /services`                                                                                                                                                           | Đã nối (`useStorefrontCatalog`)                           |
| `/login`                         | Đăng nhập, đăng ký (UC-TK-01/02)                                                                   | `POST /auth/session`, `/auth/registrations`, `/auth/refresh`, `DELETE /auth/session`                                                                                      | Đã nối (server-only, refresh token trong cookie httpOnly) |
| `/booking`                       | Báo giá nhiều bữa, gửi đơn (UC-DT-02..04)                                                          | `GET /booking-policy`, `POST /estimates`, `/orders`                                                                                                                       | Giá tạm tính lấy từ Spring                                |
| `/lookup`, `/account`            | Đơn (`/lookup` cần đăng nhập), hợp đồng, ký online, thanh toán QR, hủy bữa, đánh giá, đổi mật khẩu | `GET /orders`, `/contracts`, `POST /contracts/{id}/online-confirmation`, `/online-payment-requests`, `/cancellation-requests`, `/meals/{id}/review`, `PUT /auth/password` | Chưa chuyển (đổi mật khẩu đã nối)                         |

### Workspace `/admin` (nhân viên)

Quyền tab lấy từ `constants/permissions.ts`; danh sách rỗng nghĩa là chỉ quản lý cơ sở. API vẫn tự kiểm tra quyền.

| Màn hình › tab                               | Vai trò FE                      | Tính năng                                                                                      | API chính                                                                                                                                                   | Trạng thái                                          |
| -------------------------------------------- | ------------------------------- | ---------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------- |
| Tổng quan › Việc cần xử lý, Lịch tiệc        | Mọi vai trò nội bộ              | Khối việc theo vai trò, lịch bữa, cảnh báo dụng cụ dưới tồn tối thiểu                          | `GET /dashboard`, `/dashboard/items`, `/meals`, `/equipment-stock?belowMinimum=true`                                                                        | Cảnh báo tồn đã nối; còn lại chưa chuyển            |
| Đơn đặt tiệc, Chi tiết đơn                   | Tư vấn, Kế toán                 | Danh sách, nhận/từ chối, khảo sát, khả năng phục vụ, đặt hộ                                    | `/orders*`, `/meals/{id}/survey`, `/resource-plan`, `/customers`                                                                                            | Chưa chuyển                                         |
| Hợp đồng, Chi tiết hợp đồng                  | Tư vấn, Kế toán                 | Phát hành, ký giấy, thu tiền, phụ lục, hủy bữa, quyết toán, cần thu/cần hoàn                   | `/contracts*`, `/addenda*`, `/cancellation-requests*`, `/meals/{id}/settlement*`, `/refund-obligations`                                                     | Có hàm, chưa chuyển                                 |
| Vận hành bữa › Tiến độ                       | Tư vấn, Thủ kho                 | Chuyển trạng thái bữa                                                                          | `POST /meals/{id}/progress`                                                                                                                                 | Chưa chuyển                                         |
| Vận hành bữa › Phân công                     | Nhân sự                         | Phân công nhân viên cho bữa                                                                    | `/staff-assignments*`, `POST /meals/{id}/staff-assignments`                                                                                                 | Chưa chuyển                                         |
| Vận hành bữa › Xuất dụng cụ, Kiểm đếm        | Thủ kho                         | Số giữ theo bữa, phiếu xuất nháp, xác nhận, kiểm đếm trả về                                    | `/meals/{id}/equipment-issue-plan`, `/meals/{id}/equipment-issue`, `/equipment-issues*`                                                                     | Đã nối                                              |
| Nhân sự                                      | Nhân sự                         | Hồ sơ nhân viên                                                                                | `/staff*`                                                                                                                                                   | Chưa chuyển                                         |
| **Nguyên liệu › Phiếu nhập**                 | Thủ kho                         | Phiếu nhập theo tháng, tạo/sửa, đánh dấu lệch giá (UC-KHO-01)                                  | `GET/POST/PUT /ingredient-purchases`, `GET /ingredients?active=true`                                                                                        | Đã nối                                              |
| **Nguyên liệu › Kiểm kê**                    | Thủ kho                         | Tồn ban đầu kỳ đầu tiên, lưu tạm, nộp kiểm kê (UC-KHO-02)                                      | `GET /inventory-periods`, `/{month}`, `/{month}/lines`, `PUT /{month}/opening-stock`, `/{month}/count`                                                      | Đã nối                                              |
| **Nguyên liệu › Chốt kỳ**                    | Kế toán                         | KPI food cost, định giá bình quân, chốt, trả về kiểm kê, mở lại kỳ, gợi ý mục tiêu (UC-KHO-03) | `POST /{month}/closure`, `/count-return`, `/reopening`, `GET /{month}/target-food-cost-suggestion`, `POST /business-settings/food-cost-acceptances/{month}` | Đã nối (mục tiêu chỉ quản lý xem và đổi)            |
| **Nguyên liệu › Đề xuất giá**                | Quản lý                         | Mở đợt tháng, chấp nhận/chỉnh/bỏ qua, món bị ảnh hưởng, dùng giá gợi ý (UC-KHO-04)             | `/price-proposal-batches*`, `POST /price-proposal-lines/{id}/decision`, `GET /ingredients/{id}/affected-dishes`, `GET/PUT /dishes/{id}`                     | Đã nối                                              |
| **Nguyên liệu › Danh mục**                   | Quản lý                         | Thêm, sửa, ngừng/dùng lại nguyên liệu (UC-DM-03)                                               | `GET/POST/PUT /ingredients`                                                                                                                                 | Đã nối                                              |
| Dụng cụ › Tồn kho, Nhập mua, Đồ hư, Danh mục | Thủ kho (danh mục: quản lý sửa) | UC-DM-05, UC-KHO-05..08                                                                        | `/equipment-types*`, `/equipment-stock`, `/equipment-purchases`, `/damage-handlings` (xử lý, lịch sử)                                                       | Đã nối                                              |
| Thực đơn › Món, Set, Dịch vụ                 | Quản lý                         | Danh mục món, định lượng và giá gợi ý, set, dịch vụ (UC-DM-01..04)                             | `/dish-categories*`, `/dishes*`, `/menu-sets*`, `/services*`, `/attachments`                                                                                | Có hàm; giữ `demoStore` tới khi chuyển cùng booking |
| Báo cáo › Doanh thu, food cost; Dụng cụ      | Kế toán; Thủ kho                | UC-BC-01..03                                                                                   | `/reports/*`, `/reviews`                                                                                                                                    | Chưa chuyển                                         |
| Cài đặt › Mật khẩu của tôi                   | Mọi vai trò nội bộ              | Đổi mật khẩu                                                                                   | `PUT /auth/password`                                                                                                                                        | Đã nối (đăng nhập lại sau khi đổi)                  |
| Cài đặt › Tham số nghiệp vụ                  | Quản lý                         | TS01–TS27                                                                                      | `GET/PUT /business-settings`                                                                                                                                | Chưa chuyển                                         |
| Cài đặt › Tài khoản                          | Quản lý                         | Tạo, sửa vai trò, khóa/mở, đặt lại mật khẩu (UC-TK-03)                                         | `/accounts*`                                                                                                                                                | Đã nối                                              |

## Khoảng trống cần xử lý tiếp

Việc còn lại phía FE, có hàm sẵn nhưng chưa chuyển màn hình:

1. Màn Thực đơn (món, định lượng, set, dịch vụ, danh mục): BE đã thực thi nhưng giữ `demoStore` vì luồng `/booking`, đặt hộ và phụ lục hợp đồng chỉ có nguồn món/set/dịch vụ này. Chuyển cùng lúc với booking. Tới lúc đó form món ở Thực đơn vẫn lấy nguyên liệu từ `demoStore`, lệch với danh mục nguyên liệu đã đọc Spring.
2. Xuất dụng cụ và kiểm đếm theo bữa: hàm đã có trong `equipment.ts`, nhưng BE cần bữa thật (trạng thái PREPARING, hợp đồng ACTIVE, đã giữ dụng cụ), chỉ có khi booking và contracts được thực thi.
3. Đặt hộ khách: nối `searchCustomers` (`GET /customers`) khi màn đặt hộ chuyển sang API.

Nhóm BE đã thực thi nhưng FE chưa nối vào màn hình: settings, booking, contracts, payments, staffing, reporting, attachments. Khi chuyển nhóm nào, chuyển cả feature một lần sang hàm có sẵn trong `lib/api/<nhóm>.ts` và bỏ phần `demoStore` tương ứng.

Hạn chế của API hiện tại cần biết khi làm UI:

- Phiếu nhập nguyên liệu không có ảnh hóa đơn (`IngredientPurchaseInput` không có trường ảnh, form chưa nối upload), nên form không còn ô ảnh.
- Nguyên liệu, dụng cụ và dịch vụ không có ảnh; nguyên liệu và dụng cụ không xóa được, dùng `active=false` để ngừng.
- Đổi mật khẩu thu hồi mọi phiên, kể cả phiên hiện tại, và không trả token mới: FE xóa cookie đăng nhập và đưa về `/login`.
- `RecipeView` của `affected-dishes` chỉ có `dishId`, FE phải gọi thêm `GET /dishes/{id}` để lấy tên món.
- `GET /inventory-periods/{month}` trả 404 khi tháng chưa có kỳ; `lines` vẫn trả danh sách nguyên liệu. Kỳ được tạo khi có phiếu nhập, kiểm kê hoặc tồn ban đầu đầu tiên.
- Trạng thái kỳ chỉ có `AWAITING_CLOSE` và `CLOSED`; `null` là đang kiểm kê (nháp).

## Danh sách endpoint

### 01. Accounts — BE: Đã thực thi

| Method | Path                             | operationId             | Quyền (+ quản lý cơ sở)                                   | Hàm FE (`lib/api`)               | Màn hình FE                          | FE                |
| ------ | -------------------------------- | ----------------------- | --------------------------------------------------------- | -------------------------------- | ------------------------------------ | ----------------- |
| GET    | `/accounts`                      | `listAccounts`          | BRANCH_MANAGER                                            | `accounts.listAccounts`          | Cài đặt › Tài khoản                  | Đã nối            |
| POST   | `/accounts`                      | `createInternalAccount` | BRANCH_MANAGER                                            | `accounts.createAccount`         | Cài đặt › Tài khoản                  | Đã nối            |
| GET    | `/accounts/{accountId}`          | `getAccount`            | BRANCH_MANAGER                                            | `accounts.getAccount`            | Cài đặt › Tài khoản                  | Có hàm, chưa dùng |
| PUT    | `/accounts/{accountId}`          | `updateAccount`         | BRANCH_MANAGER                                            | `accounts.updateAccount`         | Cài đặt › Tài khoản                  | Đã nối            |
| PUT    | `/accounts/{accountId}/lock`     | `setAccountLock`        | BRANCH_MANAGER                                            | `accounts.setAccountLock`        | Cài đặt › Tài khoản                  | Đã nối            |
| PUT    | `/accounts/{accountId}/password` | `resetAccountPassword`  | BRANCH_MANAGER                                            | `accounts.resetAccountPassword`  | Cài đặt › Tài khoản                  | Đã nối            |
| PUT    | `/auth/password`                 | `changePassword`        | CUSTOMER, CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER | `accounts.changePassword`        | Cài đặt › Mật khẩu của tôi; /account | Đã nối            |
| POST   | `/auth/refresh`                  | `refreshAccess`         | Công khai                                                 | `accountTokens.refreshTokens`    | Route handler /api/auth/token        | Đã nối            |
| POST   | `/auth/registrations`            | `registerCustomer`      | Công khai                                                 | `accountTokens.registerCustomer` | /login (đăng ký)                     | Đã nối            |
| GET    | `/auth/session`                  | `currentAccount`        | CUSTOMER, CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER | `accounts.getCurrentSession`     | (chưa dùng; session lấy từ cookie)   | Có hàm, chưa dùng |
| POST   | `/auth/session`                  | `signIn`                | Công khai                                                 | `accountTokens.signIn`           | /login                               | Đã nối            |
| DELETE | `/auth/session`                  | `signOut`               | Công khai                                                 | `accountTokens.signOut`          | Menu tài khoản (storefront, admin)   | Đã nối            |
| GET    | `/customers`                     | `listCustomers`         | CONSULTANT                                                | `accounts.searchCustomers`       | Đặt hộ khách (Đơn đặt tiệc)          | Có hàm, chưa dùng |

### 02. Catalog — BE: Đã thực thi

| Method | Path                                          | operationId        | Quyền (+ quản lý cơ sở)                 | Hàm FE (`lib/api`)           | Màn hình FE                                           | FE                 |
| ------ | --------------------------------------------- | ------------------ | --------------------------------------- | ---------------------------- | ----------------------------------------------------- | ------------------ |
| GET    | `/dish-categories`                            | `categories`       | Công khai                               | `catalog.listDishCategories` | Storefront /menu, trang chủ; Thực đơn › Món           | Đã nối             |
| POST   | `/dish-categories`                            | `createCategory`   | BRANCH_MANAGER                          | `catalog.createDishCategory` | Thực đơn › Món                                        | Có hàm, chưa dùng  |
| PUT    | `/dish-categories/{categoryId}`               | `updateCategory`   | BRANCH_MANAGER                          | `catalog.updateDishCategory` | Thực đơn › Món                                        | Có hàm, chưa dùng  |
| GET    | `/dishes`                                     | `dishes`           | Công khai                               | `catalog.listDishes`         | Storefront /menu, trang chủ, tìm kiếm; Thực đơn › Món | Đã nối             |
| POST   | `/dishes`                                     | `createDish`       | BRANCH_MANAGER                          | `catalog.createDish`         | Thực đơn › Món                                        | Có hàm, chưa dùng  |
| GET    | `/dishes/{dishId}`                            | `dish`             | Công khai                               | `catalog.getDish`            | Thực đơn › Món; Nguyên liệu › Đề xuất giá             | Đã nối             |
| PUT    | `/dishes/{dishId}`                            | `updateDish`       | BRANCH_MANAGER                          | `catalog.updateDish`         | Thực đơn › Món; Nguyên liệu › Đề xuất giá             | Đã nối             |
| GET    | `/dishes/{dishId}/recipe`                     | `recipe`           | BRANCH_MANAGER                          | `catalog.getRecipe`          | Thực đơn › Món, định lượng                            | Đã nối cho quản lý |
| PUT    | `/dishes/{dishId}/recipe`                     | `updateRecipe`     | BRANCH_MANAGER                          | `catalog.updateRecipe`       | Thực đơn › Món, định lượng                            | Có hàm, chưa dùng  |
| GET    | `/ingredients`                                | `ingredients`      | BRANCH_MANAGER, STOREKEEPER, ACCOUNTANT | `catalog.listIngredients`    | Nguyên liệu › Danh mục, Phiếu nhập                    | Đã nối             |
| POST   | `/ingredients`                                | `createIngredient` | BRANCH_MANAGER                          | `catalog.createIngredient`   | Nguyên liệu › Danh mục                                | Đã nối             |
| PUT    | `/ingredients/{ingredientId}`                 | `updateIngredient` | BRANCH_MANAGER                          | `catalog.updateIngredient`   | Nguyên liệu › Danh mục                                | Đã nối             |
| GET    | `/ingredients/{ingredientId}/affected-dishes` | `affectedDishes`   | BRANCH_MANAGER                          | `catalog.listAffectedDishes` | Nguyên liệu › Đề xuất giá                             | Đã nối             |
| GET    | `/menu-sets`                                  | `menuSets`         | Công khai                               | `catalog.listMenuSets`       | Storefront /menu, trang chủ; Thực đơn › Set           | Đã nối             |
| POST   | `/menu-sets`                                  | `createMenuSet`    | BRANCH_MANAGER                          | `catalog.createMenuSet`      | Thực đơn › Set                                        | Có hàm, chưa dùng  |
| GET    | `/menu-sets/{menuSetId}`                      | `menuSet`          | Công khai                               | `catalog.getMenuSet`         | Thực đơn › Set                                        | Có hàm, chưa dùng  |
| PUT    | `/menu-sets/{menuSetId}`                      | `updateMenuSet`    | BRANCH_MANAGER                          | `catalog.updateMenuSet`      | Thực đơn › Set                                        | Có hàm, chưa dùng  |
| GET    | `/services`                                   | `services`         | Công khai                               | `catalog.listServices`       | Storefront /services, tìm kiếm; Thực đơn › Dịch vụ    | Đã nối             |
| POST   | `/services`                                   | `createService`    | BRANCH_MANAGER                          | `catalog.createService`      | Thực đơn › Dịch vụ                                    | Có hàm, chưa dùng  |
| PUT    | `/services/{serviceId}`                       | `updateService`    | BRANCH_MANAGER                          | `catalog.updateService`      | Thực đơn › Dịch vụ                                    | Có hàm, chưa dùng  |

### 03. Business settings — BE: Đã thực thi

| Method | Path                                               | operationId                | Quyền (+ quản lý cơ sở) | Hàm FE (`lib/api`)                  | Màn hình FE                        | FE                |
| ------ | -------------------------------------------------- | -------------------------- | ----------------------- | ----------------------------------- | ---------------------------------- | ----------------- |
| GET    | `/booking-policy`                                  | `policy`                   | Công khai               | `settings.getBookingPolicy`         | Storefront /booking                | Có hàm, chưa dùng |
| GET    | `/operational-policy`                              | `operationalPolicy`        | HR_MANAGER, STOREKEEPER | `settings.getOperationalPolicy`     | Vận hành bữa › Phân công, Kiểm đếm | Đã nối            |
| GET    | `/business-settings`                               | `settings`                 | BRANCH_MANAGER          | `settings.getBusinessSettings`      | Cài đặt › Tham số nghiệp vụ        | Có hàm, chưa dùng |
| PUT    | `/business-settings`                               | `update`                   | BRANCH_MANAGER          | `settings.updateBusinessSettings`   | Cài đặt › Tham số nghiệp vụ        | Có hàm, chưa dùng |
| POST   | `/business-settings/food-cost-acceptances/{month}` | `acceptFoodCostSuggestion` | BRANCH_MANAGER          | `settings.acceptFoodCostSuggestion` | Nguyên liệu › Chốt kỳ              | Đã nối            |
| GET    | `/business-settings/food-cost-acceptances/{id}`    | `foodCostAcceptance`       | BRANCH_MANAGER          | `settings.getFoodCostAcceptance`    | (chưa dùng)                        | Có hàm, chưa dùng |

### 04. Booking — BE: Đã thực thi

| Method | Path                                    | operationId      | Quyền (+ quản lý cơ sở)                                   | Hàm FE (`lib/api`)            | Màn hình FE                         | FE                |
| ------ | --------------------------------------- | ---------------- | --------------------------------------------------------- | ----------------------------- | ----------------------------------- | ----------------- |
| POST   | `/estimates`                            | `estimate`       | Công khai                                                 | `booking.estimatePrice`       | Storefront /booking, đơn đặt hộ     | Đang dùng         |
| GET    | `/meals`                                | `meals`          | CONSULTANT, STOREKEEPER, HR_MANAGER, ACCOUNTANT           | `booking.listMeals`           | Tổng quan › Lịch tiệc; Vận hành bữa | Có hàm, chưa dùng |
| GET    | `/meals/{mealId}`                       | `meal`           | CUSTOMER, CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER | `booking.getMeal`             | Vận hành bữa (chi tiết)             | Có hàm, chưa dùng |
| PUT    | `/meals/{mealId}/resource-plan`         | `resourcePlan`   | CONSULTANT                                                | `booking.saveResourcePlan`    | Chi tiết đơn › Khả năng phục vụ     | Có hàm, chưa dùng |
| PUT    | `/meals/{mealId}/survey`                | `survey`         | CONSULTANT                                                | `booking.saveSiteSurvey`      | Chi tiết đơn › Khảo sát địa điểm    | Có hàm, chưa dùng |
| GET    | `/orders`                               | `orders`         | CUSTOMER, CONSULTANT, ACCOUNTANT                          | `booking.listOrders`          | Đơn đặt tiệc › Danh sách; /account  | Có hàm, chưa dùng |
| POST   | `/orders`                               | `createOrder`    | CUSTOMER                                                  | `booking.createOrder`         | Storefront /booking                 | Có hàm, chưa dùng |
| POST   | `/orders/on-behalf`                     | `createOnBehalf` | CONSULTANT                                                | `booking.createOrderOnBehalf` | Đơn đặt tiệc (đặt hộ)               | Có hàm, chưa dùng |
| GET    | `/orders/{orderId}`                     | `order`          | CUSTOMER, CONSULTANT, ACCOUNTANT                          | `booking.getOrder`            | Chi tiết đơn; /lookup, /account     | Có hàm, chưa dùng |
| POST   | `/orders/{orderId}/acceptance`          | `accept`         | CONSULTANT                                                | `booking.acceptOrder`         | Chi tiết đơn                        | Có hàm, chưa dùng |
| POST   | `/orders/{orderId}/availability-checks` | `availability`   | CONSULTANT                                                | `booking.checkAvailability`   | Chi tiết đơn › Khả năng phục vụ     | Có hàm, chưa dùng |
| POST   | `/orders/{orderId}/rejection`           | `reject`         | CONSULTANT                                                | `booking.rejectOrder`         | Chi tiết đơn                        | Có hàm, chưa dùng |

### 05. Contracts, addenda and cancellations — BE: Đã thực thi

| Method | Path                                              | operationId           | Quyền (+ quản lý cơ sở)          | Hàm FE (`lib/api`)                   | Màn hình FE                                    | FE                |
| ------ | ------------------------------------------------- | --------------------- | -------------------------------- | ------------------------------------ | ---------------------------------------------- | ----------------- |
| GET    | `/addenda/{addendumId}`                           | `addendum`            | CUSTOMER, CONSULTANT, ACCOUNTANT | `contracts.getAddendum`              | Chi tiết hợp đồng › Phụ lục                    | Có hàm, chưa dùng |
| POST   | `/addenda/{addendumId}/cancellation`              | `cancelAddendum`      | CONSULTANT                       | `contracts.cancelAddendum`           | Chi tiết hợp đồng › Phụ lục                    | Có hàm, chưa dùng |
| POST   | `/addenda/{addendumId}/online-confirmation`       | `confirmAddendum`     | CUSTOMER                         | `contracts.confirmAddendumOnline`    | /account/contracts/[number]                    | Có hàm, chưa dùng |
| POST   | `/addenda/{addendumId}/paper-confirmation`        | `paperAddendum`       | CONSULTANT                       | `contracts.confirmAddendumOnPaper`   | Chi tiết hợp đồng › Phụ lục                    | Có hàm, chưa dùng |
| POST   | `/cancellation-requests/{requestId}/confirmation` | `confirmCancellation` | CUSTOMER, CONSULTANT             | `contracts.confirmCancellation`      | Chi tiết hợp đồng › Hủy bữa; /account          | Có hàm, chưa dùng |
| GET    | `/contracts`                                      | `contracts`           | CUSTOMER, CONSULTANT, ACCOUNTANT | `contracts.listContracts`            | Hợp đồng › Danh sách; /account                 | Có hàm, chưa dùng |
| GET    | `/contracts/{contractId}`                         | `contract`            | CUSTOMER, CONSULTANT, ACCOUNTANT | `contracts.getContract`              | Chi tiết hợp đồng; /account/contracts/[number] | Có hàm, chưa dùng |
| GET    | `/contracts/{contractId}/addenda`                 | `addenda`             | CUSTOMER, CONSULTANT, ACCOUNTANT | `contracts.listAddenda`              | Chi tiết hợp đồng › Phụ lục                    | Có hàm, chưa dùng |
| POST   | `/contracts/{contractId}/online-confirmation`     | `confirm`             | CUSTOMER                         | `contracts.confirmContractOnline`    | /account/contracts/[number]                    | Có hàm, chưa dùng |
| POST   | `/contracts/{contractId}/paper-confirmation`      | `paper`               | CONSULTANT                       | `contracts.confirmContractOnPaper`   | Chi tiết hợp đồng › Tổng quan, ký              | Có hàm, chưa dùng |
| POST   | `/meals/{mealId}/addenda`                         | `createAddendum`      | CONSULTANT                       | `contracts.createAddendum`           | Chi tiết hợp đồng › Phụ lục                    | Có hàm, chưa dùng |
| POST   | `/meals/{mealId}/addendum-preview`                | `previewAddendum`     | CONSULTANT                       | `contracts.previewAddendum`          | Chi tiết hợp đồng › Phụ lục                    | Có hàm, chưa dùng |
| POST   | `/meals/{mealId}/no-show`                         | `noShow`              | CONSULTANT                       | `contracts.recordNoShow`             | Chi tiết hợp đồng › Hủy bữa                    | Có hàm, chưa dùng |
| GET    | `/meals/{mealId}/settlement`                      | `settlement`          | CUSTOMER, CONSULTANT, ACCOUNTANT | `contracts.getSettlement`            | Chi tiết hợp đồng › Quyết toán                 | Có hàm, chưa dùng |
| POST   | `/meals/{mealId}/settlement/closure`              | `close`               | ACCOUNTANT                       | `contracts.closeSettlement`          | Chi tiết hợp đồng › Quyết toán                 | Có hàm, chưa dùng |
| GET    | `/orders/{orderId}/cancellation-requests`         | `cancellations`       | CUSTOMER, CONSULTANT, ACCOUNTANT | `contracts.listCancellationRequests` | Chi tiết hợp đồng › Hủy bữa                    | Có hàm, chưa dùng |
| POST   | `/orders/{orderId}/cancellation-requests`         | `requestCancellation` | CUSTOMER, CONSULTANT             | `contracts.requestCancellation`      | Chi tiết hợp đồng › Hủy bữa; /account          | Có hàm, chưa dùng |
| POST   | `/orders/{orderId}/contract`                      | `issue`               | CONSULTANT                       | `contracts.issueContract`            | Chi tiết đơn (phát hành HĐ)                    | Có hàm, chưa dùng |
| POST   | `/orders/{orderId}/contract-preview`              | `preview`             | CONSULTANT                       | `contracts.previewContract`          | Chi tiết đơn (xem trước HĐ)                    | Có hàm, chưa dùng |

### 06. Payments — BE: Đã thực thi

| Method | Path                                              | operationId       | Quyền (+ quản lý cơ sở)             | Hàm FE (`lib/api`)                 | Màn hình FE                                             | FE                       |
| ------ | ------------------------------------------------- | ----------------- | ----------------------------------- | ---------------------------------- | ------------------------------------------------------- | ------------------------ |
| POST   | `/contracts/{contractId}/manual-payments`         | `manual`          | ACCOUNTANT                          | `payments.recordManualPayment`     | Chi tiết hợp đồng › Thu tiền                            | Có hàm, chưa dùng        |
| POST   | `/contracts/{contractId}/online-payment-requests` | `online`          | CUSTOMER                            | `payments.requestOnlinePayment`    | /account/contracts/[number] (SePay Sandbox)             | Đã nối                   |
| POST   | `/contracts/{contractId}/refunds`                 | `refund`          | ACCOUNTANT                          | `payments.recordRefund`            | Hợp đồng › Cần hoàn                                     | Có hàm, chưa dùng        |
| GET    | `/contracts/{contractId}/transactions`            | `transactions`    | CUSTOMER, CONSULTANT, ACCOUNTANT    | `payments.listTransactions`        | Chi tiết hợp đồng › Thu tiền; /account                  | Có hàm, chưa dùng        |
| GET    | `/online-payment-requests/{requestId}`            | `onlineStatus`    | CUSTOMER, ACCOUNTANT                | `payments.getOnlinePaymentRequest` | Hợp đồng; /payment-return                               | Đã nối                   |
| POST   | `/payment-notifications`                          | `notification`    | Công khai                           | —                                  | Không có (webhook nhà cung cấp)                         | Không cần (webhook)      |
| POST   | `/payments/sepay/sandbox/ipn`                     | `sePaySandboxIpn` | Nhà cung cấp, xác thực X-Secret-Key | —                                  | Không có (IPN gateway, không phải webhook chuyển khoản) | Không gọi từ trình duyệt |
| GET    | `/refund-obligations`                             | `refundDue`       | ACCOUNTANT                          | `payments.listRefundObligations`   | Hợp đồng › Cần hoàn                                     | Có hàm, chưa dùng        |

### 07. Staffing and operations — BE: Đã thực thi

| Method | Path                                | operationId        | Quyền (+ quản lý cơ sở) | Hàm FE (`lib/api`)               | Màn hình FE              | FE                |
| ------ | ----------------------------------- | ------------------ | ----------------------- | -------------------------------- | ------------------------ | ----------------- |
| POST   | `/meals/{mealId}/progress`          | `progress`         | CONSULTANT, STOREKEEPER | `staffing.recordMealProgress`    | Vận hành bữa › Tiến độ   | Có hàm, chưa dùng |
| POST   | `/meals/{mealId}/staff-assignments` | `assign`           | HR_MANAGER              | `staffing.assignStaff`           | Vận hành bữa › Phân công | Có hàm, chưa dùng |
| GET    | `/staff`                            | `staff`            | HR_MANAGER              | `staffing.listStaff`             | Nhân sự                  | Có hàm, chưa dùng |
| POST   | `/staff`                            | `createStaff`      | HR_MANAGER              | `staffing.createStaff`           | Nhân sự                  | Có hàm, chưa dùng |
| GET    | `/staff-assignments`                | `assignments`      | HR_MANAGER              | `staffing.listStaffAssignments`  | Vận hành bữa › Phân công | Có hàm, chưa dùng |
| PUT    | `/staff-assignments/{assignmentId}` | `updateAssignment` | HR_MANAGER              | `staffing.updateStaffAssignment` | Vận hành bữa › Phân công | Có hàm, chưa dùng |
| DELETE | `/staff-assignments/{assignmentId}` | `removeAssignment` | HR_MANAGER              | `staffing.removeStaffAssignment` | Vận hành bữa › Phân công | Có hàm, chưa dùng |
| GET    | `/staff/{staffId}`                  | `staffDetail`      | HR_MANAGER              | `staffing.getStaff`              | Nhân sự                  | Có hàm, chưa dùng |
| PUT    | `/staff/{staffId}`                  | `updateStaff`      | HR_MANAGER              | `staffing.updateStaff`           | Nhân sự                  | Có hàm, chưa dùng |

### 08. Ingredients, monthly inventory and prices — BE: Đã thực thi

| Method | Path                                                     | operationId                | Quyền (+ quản lý cơ sở) | Hàm FE (`lib/api`)                          | Màn hình FE                                           | FE                |
| ------ | -------------------------------------------------------- | -------------------------- | ----------------------- | ------------------------------------------- | ----------------------------------------------------- | ----------------- |
| GET    | `/ingredient-purchases`                                  | `purchases`                | STOREKEEPER, ACCOUNTANT | `inventory.listIngredientPurchases`         | Nguyên liệu › Phiếu nhập                              | Đã nối            |
| POST   | `/ingredient-purchases`                                  | `createPurchase`           | STOREKEEPER             | `inventory.createIngredientPurchase`        | Nguyên liệu › Phiếu nhập                              | Đã nối            |
| GET    | `/ingredient-purchases/{purchaseId}`                     | `purchase`                 | STOREKEEPER, ACCOUNTANT | `inventory.getIngredientPurchase`           | (chưa dùng; danh sách đã có đủ dòng)                  | Có hàm, chưa dùng |
| PUT    | `/ingredient-purchases/{purchaseId}`                     | `updatePurchase`           | STOREKEEPER             | `inventory.updateIngredientPurchase`        | Nguyên liệu › Phiếu nhập                              | Đã nối            |
| GET    | `/inventory-periods`                                     | `periods`                  | STOREKEEPER, ACCOUNTANT | `inventory.listInventoryPeriods`            | Nguyên liệu › Kiểm kê, Chốt kỳ (xác định kỳ đầu tiên) | Đã nối            |
| GET    | `/inventory-periods/{month}`                             | `period`                   | STOREKEEPER, ACCOUNTANT | `inventory.getInventoryPeriod`              | Nguyên liệu › Kiểm kê, Chốt kỳ                        | Đã nối            |
| POST   | `/inventory-periods/{month}/closure`                     | `close_1`                  | ACCOUNTANT              | `inventory.closeInventoryPeriod`            | Nguyên liệu › Chốt kỳ                                 | Đã nối            |
| PUT    | `/inventory-periods/{month}/count`                       | `count`                    | STOREKEEPER             | `inventory.saveInventoryCount`              | Nguyên liệu › Kiểm kê                                 | Đã nối            |
| POST   | `/inventory-periods/{month}/count-return`                | `returnToCount`            | ACCOUNTANT              | `inventory.returnInventoryCount`            | Nguyên liệu › Chốt kỳ                                 | Đã nối            |
| GET    | `/inventory-periods/{month}/lines`                       | `inventoryLines`           | STOREKEEPER, ACCOUNTANT | `inventory.listInventoryLines`              | Nguyên liệu › Kiểm kê, Chốt kỳ                        | Đã nối            |
| PUT    | `/inventory-periods/{month}/opening-stock`               | `opening`                  | STOREKEEPER             | `inventory.setOpeningStock`                 | Nguyên liệu › Kiểm kê (kỳ đầu tiên)                   | Đã nối            |
| POST   | `/inventory-periods/{month}/reopening`                   | `reopen`                   | ACCOUNTANT              | `inventory.reopenInventoryPeriod`           | Nguyên liệu › Chốt kỳ                                 | Đã nối            |
| GET    | `/inventory-periods/{month}/target-food-cost-suggestion` | `targetFoodCostSuggestion` | BRANCH_MANAGER          | `inventory.getTargetFoodCostSuggestion`     | Nguyên liệu › Chốt kỳ (quản lý)                       | Đã nối            |
| GET    | `/price-proposal-batches`                                | `batches`                  | BRANCH_MANAGER          | `inventory.listPriceProposalBatches`        | Nguyên liệu › Đề xuất giá                             | Đã nối            |
| POST   | `/price-proposal-batches/current`                        | `ensureCurrent`            | BRANCH_MANAGER          | `inventory.ensureCurrentPriceProposalBatch` | Nguyên liệu › Đề xuất giá                             | Đã nối            |
| GET    | `/price-proposal-batches/{batchId}`                      | `batch`                    | BRANCH_MANAGER          | `inventory.getPriceProposalBatch`           | (chưa dùng; danh sách đợt đã đủ)                      | Có hàm, chưa dùng |
| GET    | `/price-proposal-batches/{batchId}/lines`                | `proposalLines`            | BRANCH_MANAGER          | `inventory.listPriceProposalLines`          | Nguyên liệu › Đề xuất giá                             | Đã nối            |
| POST   | `/price-proposal-lines/{lineId}/decision`                | `decision`                 | BRANCH_MANAGER          | `inventory.decidePriceProposal`             | Nguyên liệu › Đề xuất giá                             | Đã nối            |

### 09. Equipment — BE: Đã thực thi

| Method | Path                                                  | operationId      | Quyền (+ quản lý cơ sở)                 | Hàm FE (`lib/api`)                       | Màn hình FE                                                  | FE                |
| ------ | ----------------------------------------------------- | ---------------- | --------------------------------------- | ---------------------------------------- | ------------------------------------------------------------ | ----------------- |
| GET    | `/equipment-issues`                                   | `issues`         | STOREKEEPER                             | `equipment.listEquipmentIssues`          | Vận hành bữa › Xuất dụng cụ                                  | Có hàm, chưa dùng |
| POST   | `/equipment-issues/{issueId}/cancellation`            | `cancelDraft`    | STOREKEEPER                             | `equipment.cancelEquipmentIssueDraft`    | Vận hành bữa › Xuất dụng cụ                                  | Có hàm, chưa dùng |
| POST   | `/equipment-issues/{issueId}/confirmation`            | `issue_1`        | STOREKEEPER                             | `equipment.confirmEquipmentIssue`        | Vận hành bữa › Xuất dụng cụ                                  | Có hàm, chưa dùng |
| GET    | `/equipment-issues/{issueId}/count`                   | `countDetail`    | STOREKEEPER, ACCOUNTANT                 | `equipment.getEquipmentCount`            | Vận hành bữa › Kiểm đếm                                      | Có hàm, chưa dùng |
| PUT    | `/equipment-issues/{issueId}/count`                   | `count_1`        | STOREKEEPER                             | `equipment.saveEquipmentCount`           | Vận hành bữa › Kiểm đếm                                      | Có hàm, chưa dùng |
| GET    | `/equipment-purchases`                                | `purchases_1`    | STOREKEEPER, ACCOUNTANT                 | `equipment.listEquipmentPurchases`       | Dụng cụ › Nhập mua                                           | Đã nối            |
| POST   | `/equipment-purchases`                                | `purchase_1`     | STOREKEEPER                             | `equipment.createEquipmentPurchase`      | Dụng cụ › Nhập mua                                           | Đã nối            |
| GET    | `/equipment-purchases/{purchaseId}`                   | `purchaseDetail` | STOREKEEPER, ACCOUNTANT                 | `equipment.getEquipmentPurchase`         | (chưa dùng)                                                  | Có hàm, chưa dùng |
| GET    | `/equipment-stock`                                    | `stock`          | STOREKEEPER, CONSULTANT, ACCOUNTANT     | `equipment.listEquipmentStock`           | Dụng cụ › Tồn kho, Nhập mua, Đồ hư; Tổng quan (cảnh báo tồn) | Đã nối            |
| GET    | `/equipment-types`                                    | `types`          | BRANCH_MANAGER, CONSULTANT, STOREKEEPER | `equipment.listEquipmentTypes`           | Dụng cụ › Danh mục                                           | Đã nối            |
| POST   | `/equipment-types`                                    | `createType`     | BRANCH_MANAGER                          | `equipment.createEquipmentType`          | Dụng cụ › Danh mục                                           | Đã nối            |
| PUT    | `/equipment-types/{equipmentTypeId}`                  | `updateType`     | BRANCH_MANAGER                          | `equipment.updateEquipmentType`          | Dụng cụ › Danh mục                                           | Đã nối            |
| GET    | `/equipment-types/{equipmentTypeId}/damage-handlings` | `damageHistory`  | STOREKEEPER, ACCOUNTANT                 | `equipment.listEquipmentDamageHandlings` | Dụng cụ › Đồ hư (lịch sử trong drawer xử lý)                 | Đã nối            |
| POST   | `/equipment-types/{equipmentTypeId}/damage-handlings` | `handleDamage`   | STOREKEEPER                             | `equipment.handleEquipmentDamage`        | Dụng cụ › Đồ hư                                              | Đã nối            |
| GET    | `/meals/{mealId}/equipment-issue`                     | `issueDetail`    | STOREKEEPER, ACCOUNTANT                 | `equipment.getMealEquipmentIssue`        | Vận hành bữa › Xuất dụng cụ, Kiểm đếm                        | Có hàm, chưa dùng |
| GET    | `/meals/{mealId}/equipment-issue-plan`                | `issuePlan`      | STOREKEEPER                             | `equipment.getMealEquipmentIssuePlan`    | Vận hành bữa › Xuất dụng cụ                                  | Đã nối            |
| PUT    | `/meals/{mealId}/equipment-issue`                     | `draft`          | STOREKEEPER                             | `equipment.saveEquipmentIssueDraft`      | Vận hành bữa › Xuất dụng cụ                                  | Có hàm, chưa dùng |

### 10. Dashboard, reports and reviews — BE: Đã thực thi

| Method | Path                     | operationId         | Quyền (+ quản lý cơ sở)                         | Hàm FE (`lib/api`)               | Màn hình FE                           | FE                |
| ------ | ------------------------ | ------------------- | ----------------------------------------------- | -------------------------------- | ------------------------------------- | ----------------- |
| GET    | `/dashboard`             | `dashboard`         | CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER | `reporting.getDashboard`         | Tổng quan › Việc cần xử lý            | Có hàm, chưa dùng |
| GET    | `/dashboard/items`       | `dashboardItems`    | CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER | `reporting.listDashboardItems`   | Tổng quan › Việc cần xử lý            | Có hàm, chưa dùng |
| GET    | `/meals/{mealId}/review` | `reviewDetail`      | CUSTOMER, CONSULTANT, ACCOUNTANT                | `reporting.getMealReview`        | /account; Vận hành bữa                | Có hàm, chưa dùng |
| POST   | `/meals/{mealId}/review` | `review`            | CUSTOMER, CONSULTANT                            | `reporting.submitMealReview`     | /account (đánh giá bữa); Vận hành bữa | Có hàm, chưa dùng |
| GET    | `/reports/bookings`      | `bookingStatistics` | ACCOUNTANT                                      | `reporting.getBookingStatistics` | Báo cáo › Doanh thu, food cost        | Có hàm, chưa dùng |
| GET    | `/reports/equipment`     | `equipment`         | STOREKEEPER                                     | `reporting.getEquipmentReport`   | Báo cáo › Dụng cụ                     | Có hàm, chưa dùng |
| GET    | `/reports/food-cost`     | `foodCost`          | ACCOUNTANT                                      | `reporting.getFoodCostReport`    | Báo cáo › Doanh thu, food cost        | Có hàm, chưa dùng |
| GET    | `/reports/revenue`       | `revenue`           | ACCOUNTANT                                      | `reporting.getRevenueReport`     | Báo cáo › Doanh thu, food cost        | Có hàm, chưa dùng |
| GET    | `/reviews`               | `reviews`           | ACCOUNTANT                                      | `reporting.listReviews`          | Báo cáo (đánh giá)                    | Có hàm, chưa dùng |

### 11. Attachments — BE: Đã thực thi

| Method | Path                          | operationId  | Quyền (+ quản lý cơ sở)                       | Hàm FE (`lib/api`)             | Màn hình FE                                  | FE                |
| ------ | ----------------------------- | ------------ | --------------------------------------------- | ------------------------------ | -------------------------------------------- | ----------------- |
| POST   | `/attachments`                | `upload`     | CONSULTANT, ACCOUNTANT, BRANCH_MANAGER        | `attachments.uploadAttachment` | Thực đơn › Món (ảnh); Hợp đồng (bản ký giấy) | Có hàm, chưa dùng |
| GET    | `/attachments/{attachmentId}` | `attachment` | CUSTOMER (chủ sở hữu), CONSULTANT, ACCOUNTANT | `attachments.getAttachment`    | Hợp đồng (bản ký giấy)                       | Có hàm, chưa dùng |
