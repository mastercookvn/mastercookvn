#import "../reference-catalog.typ": entry, two-digit-number
#import "../../lib/dfd.typ": dfd

#let field(name) = context {
  if target() == "html" [#name: …] else [#name: #box(width: 1fr, repeat[.])]
}

#let field-table(..fields, columns: (1fr,)) = table(
  columns: columns,
  fill: none,
  stroke: none,
  inset: (x: 0pt, y: 4pt),
  column-gutter: 12pt,
  ..fields,
)

#let band(body) = table.cell(fill: black, align: center)[
  #text(fill: white, weight: "bold", body)
]

#let form-number = band(context [BM #counter(
    figure.where(kind: "form"),
  ).display(two-digit-number)])
#let blank = context if target() == "html" [ … ] else [#box(
  width: 100%,
  repeat[.],
)]

#let rules(body) = table(
  columns: (1fr,),
  align: left,
  fill: none,
  stroke: 0.6pt,
  inset: 9pt,
  body,
)

#let flows(title, d1, d3, d4, d5, algorithm, writes: true) = [
  #block(sticky: true)[*Sơ đồ luồng dữ liệu*]
  #figure(
    dfd(title, d2: false, d4: writes, d6: false),
    kind: image,
    caption: [Luồng dữ liệu #title],
  )
  *Mô tả luồng dữ liệu*
  - D1: #d1
  - D2: Không có.
  - D3: #d3
  - D4: #d4
  - D5: #d5
  - D6: Không có.

  *Thuật toán*
  #{
    set enum(numbering: "B1.")
    for step in algorithm { enum.item(step) }
  }
]

