#heading(numbering: none)[Phụ lục. Diễn giải các ký hiệu]

#table(
  columns: (auto, 1fr),
  stroke: 0.5pt,
  table.header([*Sơ đồ*], [*Ký hiệu và quy tắc*]),
  [Use case],
  [Tác nhân ở ngoài khung hệ thống; hình bầu dục biểu diễn use case. Đường nối
    liền biểu thị tác nhân tham gia use case. Mũi tên tam giác rỗng hướng đến
    tác nhân tổng quát biểu thị quan hệ kế thừa. Mũi tên nét đứt có nhãn
    «include» hướng đến use case được bao gồm; nhãn «extend» hướng đến use case
    cơ sở được mở rộng.],

  [Hoạt động],
  [Nút tròn đặc là điểm bắt đầu. Hình chữ nhật bo góc là hoạt động; hình thoi là
    điểm rẽ nhánh, điều kiện được ghi trên từng nhánh. Mũi tên chỉ thứ tự thực
    hiện.],

  [Tuần tự],
  [Đường sống biểu diễn đối tượng tham gia. Đọc thông điệp từ trên xuống theo
    chiều mũi tên; khung `alt` nhóm các nhánh theo điều kiện.],

  [Luồng dữ liệu],
  [Hình chữ nhật là nguồn hoặc đích dữ liệu, hình bo tròn là tiến trình, hai
    đường thẳng song song là kho dữ liệu. Mũi tên chỉ chiều truyền; nhãn D1–D6
    tra trong bảng mô tả. Luồng không sử dụng được vẽ bằng mũi tên nét đứt màu
    xám.],

  [Lớp và đối tượng],
  [Ô lớp chứa tên, thuộc tính và phương thức. Bội số `1`, `0..1`, `1..*` ghi ở
    đầu liên kết. Sơ đồ đối tượng dùng tên đối tượng và giá trị thuộc tính cụ
    thể tại một thời điểm.],

  [Thành phần và triển khai],
  [Thành phần biểu diễn đơn vị phần mềm; nút biểu diễn môi trường chạy. Ghi tên
    kết nối hoặc giao thức trên đường liên kết khi cần.],
)
