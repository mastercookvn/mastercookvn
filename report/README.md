# Báo cáo MastercookVN

Báo cáo sử dụng Typst, với năm chương từ tổng quan đến tổng kết.
Dấu `…` đánh dấu nội dung và hình cần bổ sung.

## Công cụ

Cần cài `just`, Typst 0.15.1 và `typstyle` 0.15.1. Phông chữ
SVN-Times New Roman 2 nằm trong `src/assets/fonts/` và được dùng khi biên dịch.
Gói Typst được tải tự động khi biên dịch lần đầu.

Từ thư mục gốc của kho mã:

- `just report::build`: tạo PDF và HTML trong `report/build/`.
- `just report::build-pdf`: tạo PDF.
- `just report::watch`: tự động biên dịch PDF khi nội dung thay đổi.
- `just report::format`: định dạng mã Typst.
- `just report::format-check`: kiểm tra định dạng.

Tài liệu nghiệp vụ trong `docs/src/` là nguồn chuẩn cho nội dung báo cáo.
Tài liệu tham khảo được quản lý trong `src/ref.bib`. Biểu mẫu và quy định hợp đồng
nằm trong [`src/chapter1/business-forms/contract.typ`](src/chapter1/business-forms/contract.typ); ca sử dụng có thể tham chiếu đến
chúng qua các trường `forms` và `business-rules`.

## Sơ đồ Mermaid

Nhập `diagram` từ `src/lib/diagrams.typ` và đặt mã Mermaid trong `figure`
với `kind: image`, chú thích và văn bản thay thế. Sơ đồ lớn có thể đặt trong
tệp `.mmd` riêng và đọc bằng `read()`. Xem sơ đồ tuần tự
mẫu tại [`src/chapter2/booking.typ`](src/chapter2/booking.typ). Gói Merman được chốt phiên bản
trong thư viện sơ đồ và `requirements.typ` để CI tải vào bộ nhớ đệm.

## Sơ đồ D2

Nhập `d2` từ `src/lib/diagrams.typ` và đặt mã D2 trong tệp `.d2` riêng, đọc
bằng `read()` trong `figure` với chú thích và văn bản thay thế. Bố cục dùng
bộ máy ELK. Gói tiago được chốt phiên bản trong thư viện sơ đồ và
`requirements.typ` để CI tải vào bộ nhớ đệm.
