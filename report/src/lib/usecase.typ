#let usecase(
  id: none,
  name: none,
  description: none,
  actors: none,
  priority: none,
  trigger: none,
  pre-conditions: none,
  post-conditions: none,
  basic-flow: none,
  alternate-flow: none,
  exception-flow: none,
  forms: none,
  business-rules: none,
  nf-requirements: none,
  column-widths: (9em, 1fr),
) = {
  let fields = (
    "Mã ca sử dụng": id,
    "Tên ca sử dụng": name,
    "Mô tả": description,
    "Tác nhân": actors,
    "Mức ưu tiên": priority,
    "Sự kiện kích hoạt": trigger,
    "Tiền điều kiện": pre-conditions,
    "Hậu điều kiện": post-conditions,
    "Luồng chính": basic-flow,
    "Luồng thay thế": alternate-flow,
    "Luồng ngoại lệ": exception-flow,
    "Biểu mẫu": forms,
    "Quy tắc nghiệp vụ": business-rules,
    "Yêu cầu phi chức năng": nf-requirements,
  )

  // Build a flat cell array from only the non-none fields: bold label then
  // value, alternating, matching the two-column table layout.
  let cells = fields
    .pairs()
    .filter(pair => pair.at(1) != none)
    .map(pair => ([*#pair.at(0)*], pair.at(1)))
    .flatten()

  show table: set par(justify: false)

  table(
    columns: column-widths,
    align: left,
    stroke: 0.5pt,
    ..cells
  )
}

// usecase-figure: wraps a usecase table in a figure so it appears in the
// "Danh mục bảng biểu" outline and can be cross-referenced.
// breakable defaults to true because use-case tables are often long and must
// be allowed to split across pages.
#let usecase-figure(
  usecase-data,
  breakable: true,
  caption: none,
) = {
  show figure: set block(breakable: breakable)

  figure(
    caption: caption,
    usecase-data,
  )
}
