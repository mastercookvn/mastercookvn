== Mô tả nghiệp vụ tài khoản và danh mục

Khách có thể đăng ký tài khoản để tự đặt tiệc; khách chưa đăng nhập vẫn có thể
xem danh mục và tạm tính giá. Quản lý cơ sở cấp quyền cho nhân sự và duy trì
danh mục, tham số nghiệp vụ; thủ kho cùng quản lý danh mục dụng cụ. Loại tiệc
được nhập ở từng bữa, nên không có ca sử dụng riêng để quản lý danh mục loại
tiệc.

#table(
  columns: (auto, 1fr, auto),
  table.header([*Mã*], [*Ca sử dụng*], [*Tác nhân chính*]),
  [UC-TK-01], [Đăng ký tài khoản khách], [Khách hàng],
  [UC-TK-02],
  [Đăng nhập, đăng xuất, đổi mật khẩu],
  [Khách hàng, nhân sự nội bộ],

  [UC-TK-03], [Quản lý tài khoản nội bộ và phân quyền], [Quản lý cơ sở],

  [UC-DM-01], [Quản lý loại món và món ăn], [Quản lý cơ sở],

  [UC-DM-02], [Quản lý bộ thực đơn], [Quản lý cơ sở],
  [UC-DM-03], [Quản lý nguyên liệu và định lượng món], [Quản lý cơ sở],

  [UC-DM-04], [Quản lý dịch vụ], [Quản lý cơ sở],
  [UC-DM-05], [Quản lý danh mục dụng cụ], [Quản lý cơ sở, thủ kho],

  [UC-DM-07], [Quản lý tham số nghiệp vụ], [Quản lý cơ sở],
)
