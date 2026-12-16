#import "../lib/dfd.typ": dfd
#import "../lib/usecase.typ": usecase, usecase-figure

#usecase-figure(
  usecase(
    id: "UC-HD-01",
    name: [Lập và phát hành hợp đồng],
    actors: [Nhân viên tư vấn],
    trigger: [Tư vấn xác nhận nhận đơn (UC-DT-05).],
    pre-conditions: [Đơn đã được nhận trong cùng thao tác; giữ chỗ tạm còn
      hạn.],
    post-conditions: [Hợp đồng đã chốt nội dung và giá, chờ xác nhận và đặt
      cọc.],
    basic-flow: [
      + Lấy thông tin hai bên, nội dung từng bữa, phụ thu và phí vận chuyển đã
        ghi qua khảo sát.
      + Tính tổng từng bữa, tổng hợp đồng, mức cọc tối thiểu và hạn cọc.
      + Lưu bản chốt, phát hành hợp đồng cùng thao tác nhận đơn và hiển thị
        trong hồ sơ khách.
    ],
    alternate-flow: [Khách không có tài khoản: tư vấn in hợp đồng để ký tại quầy
      (UC-HD-02).],
    exception-flow: [Giữ chỗ tạm hết hạn: không phát hành; đơn hết hạn.],
    forms: [#link(<bm5>)[BM5 — Phiếu lập hợp đồng đặt tiệc].],
    business-rules: [
      BR01, BR04, BR07, BR08; TS02, TS05, TS06. Xem phần xác nhận và đặt cọc của
      #link(<qd3>)[QĐ3].
    ],
  ),
  caption: [Đặc tả ca sử dụng lập và phát hành hợp đồng],
) <uc-hd-01>

#block(sticky: true)[*Sơ đồ luồng dữ liệu*]

#figure(
  dfd(
    [Lập và phát hành hợp đồng],
    d2: false,
    d6: false,
  ),
  kind: image,
  caption: [Luồng dữ liệu lập và phát hành hợp đồng],
) <dfd-hd-01>

*Thuật toán*

#[
  #set enum(numbering: "B1.")

  + Nhận D1 trong thao tác nhận đơn; đọc D3 theo mã đơn.
  + Kiểm tra đơn đủ điều kiện nhận, giữ chỗ tạm còn hạn và đơn chưa có hợp đồng
    khác. Nếu không hợp lệ, dừng và không phát hành.
  + Tính giá từng bữa và tổng hợp đồng từ dữ liệu khảo sát. Tính mức cọc tối
    thiểu theo TS02; lấy hạn cọc bằng hạn giữ chỗ, không kéo dài theo hiệu lực
    báo giá.
  + Tạo bản chốt D4 và lưu cùng thao tác nhận đơn. Khoản cọc thực thu được ghi ở
    ca thanh toán sau khi phát hành.
  + Trả D5 để xem hợp đồng hoặc in bản ký tại quầy.
]
