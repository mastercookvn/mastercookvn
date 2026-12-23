#import "@preview/cetz:0.3.4": canvas, draw

#let dfd(
  center-text,
  d1: true,
  d2: true,
  d3: true,
  d4: true,
  d5: true,
  d6: true,
) = canvas(length: 0.85cm, {
  import draw: *

  let rx = 3.2
  let ry = 1.5
  let ey(x) = ry * calc.sqrt(1 - (x / rx) * (x / rx))

  let box(c, w, h, body) = {
    rect(
      (c.at(0) - w / 2, c.at(1) - h / 2),
      (c.at(0) + w / 2, c.at(1) + h / 2),
      fill: white,
    )
    content(c, text(weight: "bold", size: 9pt, body))
  }
  box((0, 3.7), 4, 1, [Người dùng])
  box((-7, 0), 3, 1, [Thiết bị nhập])
  box((7, 0), 3, 1, [Thiết bị xuất])

  line((-3, -3.2), (3, -3.2))
  line((-3, -4.4), (3, -4.4))
  content((0, -3.8), text(weight: "bold", size: 9pt)[Bộ nhớ phụ])

  circle((0, 0), radius: (rx, ry), fill: luma(220))
  content((0, 0), text(weight: "bold", size: 9pt, center-text))

  let flow(a, b, label, lpos, on) = {
    if on {
      line(a, b, mark: (end: ">", fill: black))
    } else {
      line(
        a,
        b,
        mark: (end: ">", fill: gray),
        stroke: (paint: gray, dash: "dashed"),
      )
    }
    content(lpos, text(size: 9pt, label))
  }

  flow((-1, 3.2), (-1, ey(-1)), [D1], (-1.6, 2.4), d1)
  flow((-5.5, 0), (-rx, 0), [D2], (-4.4, 0.4), d2)
  flow((-1, -3.2), (-1, -ey(-1)), [D3], (-1.6, -2.4), d3)
  flow((1, -ey(1)), (1, -3.2), [D4], (1.6, -2.4), d4)
  flow((rx, 0), (5.5, 0), [D5], (4.4, 0.4), d5)
  flow((1, ey(1)), (1, 3.2), [D6], (1.6, 2.4), d6)
})
