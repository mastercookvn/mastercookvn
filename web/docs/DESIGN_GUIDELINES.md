# Quy tắc thiết kế

Mục tiêu: giao diện sang trọng, thanh lịch của một dịch vụ tiệc nấu sẵn Việt Nam, đúng theo Prototype 5.11. Không dùng bố cục mẫu hay giá trị ước lượng.

## Căn chỉnh

- Prototype 5.11 (PDF và bản HTML đính kèm trong PDF) là nguồn chuẩn. Khoảng cách, cỡ chữ và lưới lấy từ prototype, không ước lượng bằng mắt.
- Khi design có giá trị lặp lại, đưa vào token trong `src/app/globals.css` thay vì viết giá trị tuỳ ý như `mt-[37px]`.
- Kiểm tra bằng cách đặt ảnh chụp trang cạnh prototype ở các độ rộng 390, 768, 1280 và 1440px. Người làm phải tự duyệt, không dừng ở việc build qua.

## Những điều không được có

- Icon từ thư viện, emoji, hay icon của trình duyệt (mũi tên select, nút tăng giảm số).
- Gradient tím/xanh, chữ gradient, nền blob mờ, hiệu ứng kính.
- Bóng cứng, viền đậm, bo góc lớn. Trang khách: nút và ô nhập bo 6 px, thẻ bo 8 px, viền 1 px màu `--color-line`; chỉ thẻ bấm được mới nổi bóng nhẹ `--shadow-raised` khi rê chuột. Thẻ không có ảnh thì không chừa khung ảnh trống.
- Mascot ngoài logo, trừ vai trò hướng dẫn: lời nhắc ở hero, hướng dẫn đặt tiệc, thông báo và màn gửi đơn xong.
- Câu chữ nói nấu tại chỗ, nấu tại nhà khách. Mô hình là nấu sẵn tại bếp rồi mang đến.
- Các mục trong danh sách "Những gì UI không được có" ở mục 1 của prototype.

## Độ đậm chữ

Trang khách: tiêu đề lớn dùng 600, nhãn và nút dùng 600, nội dung dùng 400. Không dùng 300 vì chữ nhợt, khó đọc. Khác với mục 2.4 của prototype theo yêu cầu đã chốt.

Trang quản trị chỉ đậm ở chỗ cần tìm trước: nội dung, ô nhập và ô bảng 400; nút, nhãn, menu và cột đầu của bảng 500; tiêu đề trang, tiêu đề thẻ, tiêu đề cột và mục đang chọn 600; số KPI và dòng tổng tiền 700. Không dùng 800.

## Thang chữ trang quản trị

Nội dung 17 px, bảng 16,5 px, tiêu đề cột 15 px, chữ phụ 14 đến 15,5 px, nhãn trạng thái 15 px, tiêu đề thẻ 19 px, tiêu đề trang và số KPI 28 px. Sidebar rộng 248 px. Bố cục dày: nội dung trải hết chiều ngang, khoảng cách giữa các khối 10 đến 12 px.

Thang này được khai báo trong `[data-surface="workspace"]` ở `globals.css` bằng cách đặt lại các token `--text-*` và `--space-*`. Vì vậy trong trang quản trị, tên token không còn trùng số px (`--text-14` là 16 px). Muốn chỉnh cỡ chữ thì sửa tại đó, không viết px trực tiếp.

Nhãn trạng thái chỉ dùng màu nền và màu chữ, không có chấm tròn. Hai điểm này khác mục 2.6 và 2.8 của prototype theo yêu cầu đã chốt.

## Hệ thống đã cài

| Thành phần  | Lựa chọn                                                                                                   | Ghi chú                                                                                                                                      |
| ----------- | ---------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| Màu         | Token trong `globals.css`                                                                                  | Theo mục 2.3 và 2.8. Đã xoá bảng màu mặc định của Tailwind. Vùng quản lý ghi đè token dưới `[data-surface="workspace"]`.                     |
| Cỡ chữ      | Trang khách: thang ngữ nghĩa `--text-caption` … `--text-hero`; trang quản trị: token theo px (`text-14-5`) | Mỗi cỡ ngữ nghĩa đi kèm `--line-height`. Khoảng cách dùng `--space-1` đến `--space-9`. Khi thêm cỡ mới, cập nhật cả `src/lib/utils.ts`.      |
| Font        | Trang khách: Geist, và Merriweather (trục `opsz`) cho tiêu đề `h1`–`h3`. Trang quản trị: Be Vietnam Pro    | Be Vietnam Pro nạp ở `components/layout/workspace/workspaceFont.ts`.                                                                         |
| Icon        | 50 icon tự vẽ trong `@/components/icons`                                                                   | Mỗi icon một file. ESLint chặn các thư viện icon.                                                                                            |
| Logo        | `Logo`, `LogoMark` trong `components/brand`                                                                | Nhận `tone` light hoặc dark.                                                                                                                 |
| Kiểu dáng   | CSS đặt cạnh chức năng và tiện ích Tailwind                                                                | `features/<chức năng>/<chức năng>.css`, `components/ui/ui.css`. `globals.css` import tất cả.                                                 |
| Primitive   | Base UI (`@base-ui/react`)                                                                                 | Hiện dùng cho `Dialog`.                                                                                                                      |
| Biến thể    | `cva` và `cn()`                                                                                            |                                                                                                                                              |
| Biểu mẫu    | `react-hook-form`, `zodResolver`, `zod`                                                                    | Schema dùng chung ở `src/lib/validation.ts` (họ tên, SĐT, địa chỉ, số tiền). `mode: LIVE_VALIDATION_MODE` để báo lỗi ngay khi gõ hoặc rời ô. |
| Chuyển động | CSS và IntersectionObserver, `components/motion`                                                           | M01 đến M14 theo mục 3. Không thêm thư viện. Trạng thái ẩn chỉ bật khi script đã chạy; tôn trọng `prefers-reduced-motion`.                   |

## Thêm icon

Tạo `src/components/icons/TenIcon.tsx` trên lưới 24 px, thêm một dòng vào `index.ts`, rồi dùng:

```tsx
import { BowlIcon } from "@/components/icons";

<BowlIcon size={24} />;
```

Nét chính theo `currentColor`, nét phụ dùng `--icon-accent` (vàng ở trang khách, cùng màu nét ở trang quản lý).
