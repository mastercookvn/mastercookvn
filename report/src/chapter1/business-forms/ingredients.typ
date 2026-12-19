#import "../reference-catalog.typ": entry, two-digit-number
#import "form-support.typ": (
  band, blank, field, field-table, flows, form-number, rules,
)

==== Phiếu nhập nguyên liệu

#figure(
  {
    set text(size: 11pt)
    table(
      columns: (2cm, 1fr),
      align: left,
      fill: none,
      stroke: 0.6pt,
      inset: 6pt,
      table.header(
        repeat: false,
        form-number, band[Phiếu nhập nguyên liệu],
      ),
      table.cell(colspan: 2)[
        *Thông tin phiếu*
        #field-table(
          columns: (1fr, 1fr),
          field[Mã phiếu],
          field[Ngày nhập],
          field[Nhà cung cấp],
          field[Số điện thoại],
          field[Người nhập],
        )
      ],
      table.cell(colspan: 2)[
        *Chi tiết nhập*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Nguyên liệu*],
            [*Lượng theo đơn vị chuẩn*],
            [*Đơn giá*],
            [*Thành tiền*],
            [*Lệch giá hiện hành*],
          ),
          blank, blank, blank, blank, blank,
          blank, blank, blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Tổng*
        #field-table(columns: (1fr, 1fr), field[Tổng phiếu])
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Phiếu nhập nguyên liệu],
) <ingredient-purchase-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Phiếu nhập không gắn bữa; lượng phải dương,
      giá không âm và dùng đơn vị chuẩn. Tháng đã chốt không được sửa; sửa hoặc
      thêm sau nộp kiểm kê đưa kỳ về nháp.]) <br-ingredient-purchase>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định nhập nguyên liệu],
) <ingredient-purchase-rules>

#flows(
  [nhập nguyên liệu],
  [Thông tin nhập của thủ kho.],
  [Danh mục, giá hiện hành và trạng thái kỳ.],
  [Phiếu nhập và chi tiết.],
  [Tổng phiếu và cảnh báo lệch giá.],
  (
    [Nếu gửi lại yêu cầu với cùng khóa chống trùng, trả phiếu đã lưu và không
      tạo phiếu thứ hai.],
    [Kiểm tra dữ liệu và trạng thái kỳ theo @br-ingredient-purchase.],
    [Với lượng $q_i$ và đơn giá $p_i$ của dòng $i$, tính thành tiền $q_i p_i$ và
      tổng phiếu $sum_i q_i p_i$; ghi phiếu và người nhập.],
  ),
)

==== Phiếu kiểm kê nguyên liệu cuối tháng

#figure(
  {
    set text(size: 11pt)
    table(
      columns: (2cm, 1fr),
      align: left,
      fill: none,
      stroke: 0.6pt,
      inset: 6pt,
      table.header(
        repeat: false,
        form-number, band[Phiếu kiểm kê nguyên liệu],
      ),
      table.cell(colspan: 2)[
        *Kỳ kiểm kê*
        #field-table(
          columns: (1fr, 1fr),
          field[Tháng],
          field[Người kiểm kê],
          field[Thời điểm kiểm kê],
        )
      ],
      table.cell(colspan: 2)[
        *Chi tiết kiểm kê*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Nguyên liệu*],
            [*Tồn đầu*],
            [*Tổng nhập*],
            [*Lượng tối đa*],
            [*Lượng thực tế cuối kỳ*],
          ),
          blank, blank, blank, blank, blank,
          blank, blank, blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Kỳ đầu*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Nguyên liệu*], [*Lượng tồn ban đầu*], [*Đơn giá tồn ban đầu*]
          ),
          blank, blank, blank,
          blank, blank, blank,
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Phiếu kiểm kê nguyên liệu],
) <inventory-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Không xuất hoặc trừ nguyên liệu theo bữa.
      Lượng kiểm kê không âm và không vượt tồn đầu cộng nhập; phải nhập đủ trước
      khi nộp kiểm kê. Tồn đầu lấy từ kỳ trước đã chốt, trừ kỳ
      đầu.]) <br-inventory>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định kiểm kê],
) <inventory-rules>

#flows(
  [kiểm kê nguyên liệu],
  [Lượng kiểm kê của thủ kho.],
  [Tồn đầu, phiếu nhập và trạng thái kỳ.],
  [Kết quả kiểm kê và trạng thái kỳ.],
  [Kết quả kiểm tra hoặc lỗi.],
  (
    [Tổng hợp tồn đầu và nhập, nhận lượng thực tế.],
    [Với mỗi nguyên liệu, kiểm tra $0 <= q_c <= q_0 + q_n$, trong đó $q_c$ là
      lượng kiểm kê, $q_0$ là lượng đầu và $q_n$ là tổng lượng nhập. Theo
      @br-inventory, lưu nháp hoặc nộp khi đầy đủ.],
  ),
)

==== Bản chốt kỳ nguyên liệu

#figure(
  {
    set text(size: 11pt)
    table(
      columns: (2cm, 1fr),
      align: left,
      fill: none,
      stroke: 0.6pt,
      inset: 6pt,
      table.header(
        repeat: false,
        form-number, band[Bản chốt kỳ],
      ),
      table.cell(colspan: 2)[
        *Kỳ*
        #field-table(
          columns: (1fr, 1fr),
          field[Tháng],
          field[Người chốt],
          field[Thời điểm chốt],
        )
      ],
      table.cell(colspan: 2)[
        *Giá trị tồn theo nguyên liệu*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr, 1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Nguyên liệu*],
            [*Giá trị đầu*],
            [*Giá trị nhập*],
            [*Lượng kiểm kê*],
            [*Đơn giá tồn*],
            [*Giá trị cuối*],
          ),
          blank, blank, blank, blank, blank, blank,
          blank, blank, blank, blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Kết quả*
        #field-table(
          columns: (1fr, 1fr),
          field[Chi phí tiêu thụ],
          field[Doanh thu món],
          field[Tỷ lệ chi phí nguyên liệu thực tế],
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Bản chốt kỳ nguyên liệu],
) <period-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Đơn giá tồn bình quân bằng tổng giá trị đầu
      và nhập chia tổng lượng đầu và nhập; mẫu số bằng 0 thì giá bằng 0. Chi phí
      tiêu thụ bằng giá trị đầu cộng nhập trừ giá trị cuối; tỷ lệ chi phí nguyên
      liệu bằng chi phí chia doanh thu món cùng tháng, doanh thu bằng 0 thì chưa
      xác định. Chỉ chốt khi các bữa trong tháng đã phục vụ xong và có tiền món,
      chênh lệch đã đối chiếu.]) <br-period>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định chốt kỳ],
) <period-rules>

#flows(
  [chốt kỳ nguyên liệu],
  [Yêu cầu chốt kỳ của kế toán.],
  [Kiểm kê, nhập và doanh thu món.],
  [Bản chốt kỳ.],
  [Chi phí và tỷ lệ thực tế.],
  (
    [Kiểm tra kỳ chờ chốt và đối chiếu chênh lệch kiểm kê. Kỳ đầu dùng tồn ban
      đầu đã nhập; các kỳ sau phải có kỳ trước đã chốt. Nếu còn bữa trong tháng
      chưa phục vụ xong hoặc chưa có tiền món thì chưa chốt theo @br-period.],
    [Với mỗi nguyên liệu $i$, gọi $q_0, q_n, q_c$ lần lượt là lượng đầu, lượng
      nhập và lượng kiểm kê cuối; $V_0, V_n$ là giá trị đầu và nhập. Nếu
      $q_0 + q_n > 0$ thì $p = (V_0 + V_n) / (q_0 + q_n)$; nếu bằng 0 thì
      $p = 0$ và không ghi tồn cuối dương khi chưa bổ sung nguồn. Giá trị tồn
      cuối $V_c = q_c p$; chi phí tiêu thụ tháng là
      $C = sum_i (V_(0 i) + V_(n i) - V_(c i))$.],
    [Doanh thu món $R$ là tổng tiền món của các bữa bắt đầu trong tháng đã phục
      vụ xong: chờ kiểm đếm, chờ quyết toán hoặc hoàn tất. Không tính cọc chưa
      thực hiện, thuế, dịch vụ, bồi thường hay tiền giữ lại do hủy. Nếu $R > 0$
      thì tỷ lệ chi phí nguyên liệu thực tế là $100% C / R$; nếu $R = 0$ thì
      chưa xác định. Chốt khi đủ điều kiện; giá tồn này độc lập giá đề xuất
      nguyên liệu.],
  ),
)

==== Đợt đề xuất giá nguyên liệu

#figure(
  {
    set text(size: 11pt)
    table(
      columns: (2cm, 1fr),
      align: left,
      fill: none,
      stroke: 0.6pt,
      inset: 6pt,
      table.header(
        repeat: false,
        form-number, band[Đợt đề xuất giá],
      ),
      table.cell(colspan: 2)[
        *Đợt*
        #field-table(columns: (1fr, 1fr), field[Tháng], field[Thời điểm tạo])
      ],
      table.cell(colspan: 2)[
        *Giá nguyên liệu*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Nguyên liệu*],
            [*Giá cũ*],
            [*Giá đề xuất*],
            [*Giá được chọn*],
            [*Chênh lệch*],
          ),
          blank, blank, blank, blank, blank,
          blank, blank, blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Xử lý từng dòng*
        #field-table(
          columns: (1fr, 1fr),
          field[Nguyên liệu],
          field[Quyết định],
          field[Người xử lý],
          field[Thời điểm xử lý],
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Đợt đề xuất giá nguyên liệu],
) <price-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Hệ thống tạo theo lịch mỗi tháng một đợt cho
      nguyên liệu có nhập trong 30 ngày trước đầu tháng. Nếu lịch không chạy,
      quản lý có thể yêu cầu tạo bù đợt tháng hiện tại; kể cả chạy muộn vẫn dùng
      mốc đầu tháng và không tạo đợt thứ hai. Giá đề xuất là bình quân đơn giá
      theo lượng và trọng số 1,5; 1,5; 2 cho ba khoảng 10 ngày từ cũ đến mới,
      làm tròn kết quả cuối đến đồng. Quản lý chấp nhận, sửa hoặc bỏ qua; không
      tự đổi giá bán món.]) <br-price-proposal>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định đề xuất giá],
) <price-rules>


Sơ đồ dưới đây chỉ mô tả thao tác của quản lý khi mở đợt để xử lý hoặc yêu cầu
tạo bù. Việc hệ thống tự tạo đợt theo lịch đầu tháng là tác vụ tự động nằm ngoài
sơ đồ, không xuất phát từ người dùng. Nếu lịch không chạy, quản lý yêu cầu tạo
bù theo cùng mốc đầu tháng.

#flows(
  [xử lý đợt giá],
  [Quản lý mở đợt hoặc yêu cầu tạo bù nếu lịch không chạy.],
  [Đợt đã tạo, các dòng đề xuất và quyết định đã ghi; phiếu nhập 30 ngày và giá
    hiện hành khi tạo bù.],
  [Đợt, quyết định và giá được chọn.],
  [Giá đề xuất và món bị ảnh hưởng.],
  (
    [Nếu lịch không chạy, quản lý yêu cầu tạo bù; hệ thống giữ mốc đầu tháng và
      không tạo đợt thứ hai theo @br-price-proposal. Với mỗi nguyên liệu có nhập
      trong 30 ngày trước mốc đó, gọi $q_i$, $p_i$ là lượng và đơn giá nhập,
      $w_i$ là trọng số 1,5; 1,5; 2 theo ba khoảng 10 ngày từ cũ đến mới. Giá đề
      xuất là $floor((sum_i q_i p_i w_i) / (sum_i q_i w_i) + 1 / 2)$ đồng: chỉ
      làm tròn kết quả cuối, đúng nửa làm tròn lên, không dùng @ts-rounding.
      Không có nhập thì không đưa nguyên liệu vào đợt và giữ giá hiện hành,
      không tạo giá 0 thay dữ liệu thiếu.],
    [Quản lý mở đợt đã được tạo tự động hoặc tạo bù.],
    [Quản lý quyết định từng dòng; hệ thống lưu quyết định cùng người xử lý và
      thời điểm. Nếu chấp nhận hoặc chỉnh giá, cập nhật giá hiện hành của nguyên
      liệu và hiển thị giá gợi ý mới cho các món bị ảnh hưởng. Nếu bỏ qua, giữ
      giá nguyên liệu. Giá bán món chỉ đổi khi quản lý chọn giá bán.],
  ),
)

==== Thuật toán ước tính giá món

Thuật toán này mô tả phép tính trong quản lý nguyên liệu và định lượng món,
không bổ sung biểu mẫu hay quy trình riêng @mastercookvn-specification.

#[
  #set enum(numbering: "B1.")

  + Nếu món chưa có định lượng nguyên liệu, không tính giá gợi ý; quản lý nhập
    giá bán thủ công.
  + Với một bàn ăn chuẩn 10 suất, gọi $q_i$ là định lượng nguyên liệu $i$, $p_i$
    là giá hiện hành theo cùng đơn vị chuẩn; chi phí ước tính
    $C = sum_i q_i p_i$.
  + Gọi $f$ là tỷ lệ chi phí nguyên liệu mục tiêu hiện hành, $u$ là đơn vị làm
    tròn tại @ts-rounding. Nếu $f <= 0$ thì báo cấu hình không hợp lệ và không
    tính giá. Nếu $f > 0$, giá món gợi ý là $P = u floor(C / (f u) + 1 / 2)$.
    Không làm tròn $C$ trước khi chia; chỉ làm tròn kết quả cuối, đúng nửa làm
    tròn lên.
  + Hiển thị giá gợi ý so với giá bán hiện tại; quản lý quyết định chấp nhận
    hoặc nhập giá khác, không tự đổi giá bán. Đây là chi phí ước tính theo định
    lượng, không phải chi phí tiêu thụ hay tỷ lệ thực tế chốt theo tháng tại
    @period-form.
]

