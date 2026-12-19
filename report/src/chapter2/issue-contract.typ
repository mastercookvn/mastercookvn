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
      + Tính tổng từng bữa, tổng hợp đồng, mức cọc tối thiểu và hạn cọc. Hiệu
        lực báo giá không gia hạn giữ chỗ hoặc hạn ký và cọc.
      + Lưu bản chốt, phát hành hợp đồng cùng thao tác nhận đơn và hiển thị
        trong hồ sơ khách.
    ],
    alternate-flow: [Khách không có tài khoản: tư vấn in hợp đồng để ký tại quầy
      (UC-HD-02).],
    exception-flow: [Giữ chỗ tạm hết hạn: không phát hành; đơn hết hạn.],
    forms: [@contract-form — Phiếu lập hợp đồng đặt tiệc.],
    business-rules: [
      @br-multi-meal, @br-pricing, @br-reservation, @br-deposit; @ts-deposit,
      @ts-quote, @ts-reservation, @ts-rounding. Xem phần xác nhận và đặt cọc của
      @contract-rules.
    ],
  ),
  caption: [Đặc tả ca sử dụng lập và phát hành hợp đồng],
) <uc-hd-01>
