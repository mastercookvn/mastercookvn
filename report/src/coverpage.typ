#import "./lib/metadata.typ": project-metadata

#let coverpage() = context {
  set page(numbering: none)
  set align(center)

  if target() == "html" {
    [#project-metadata.university \
      #project-metadata.school \
      #project-metadata.faculty]

    image("assets/images/uit-logo.jpg", width: 25%, alt: "Logo UIT")
    [ĐỒ ÁN MÔN PHƯƠNG PHÁP PHÁT TRIỂN PHẦN MỀM HƯỚNG ĐỐI TƯỢNG \
      MÃ MÔN: SE100.R11 — NHÓM 15 \
      #upper(project-metadata.vietnamese-report-title)]

    [GIẢNG VIÊN HƯỚNG DẪN: #upper(project-metadata.supervisor-name)]
    [SINH VIÊN THỰC HIỆN:]
    for student in project-metadata.students {
      [#upper(student.name) -- #student.id \
      ]
    }
    let today = datetime.today(offset: 7)
    [TP. Hồ Chí Minh, ngày #today.day() tháng #today.month() năm #today.year()]
  } else {
    rect(
      width: 100%,
      height: 100%,
      fill: none,
      stroke: 1pt + black,
      inset: 2em,
      [
        #set text(weight: "bold")
        #text(size: 14pt, project-metadata.university) \
        #text(size: 16pt, project-metadata.school) \
        #text(size: 16pt, project-metadata.faculty)

        #v(2em)
        #image("assets/images/uit-logo.jpg", width: 25%, alt: "Logo UIT")

        #v(2em)
        #text(
          size: 16pt,
        )[ĐỒ ÁN MÔN PHƯƠNG PHÁP PHÁT TRIỂN PHẦN MỀM HƯỚNG ĐỐI TƯỢNG]
        #linebreak()
        #text(size: 14pt)[MÃ MÔN: SE100.R11 — NHÓM 15]
        #v(1em)
        #text(size: 15pt, upper(project-metadata.vietnamese-report-title))

        #v(2em)
        #grid(
          columns: (auto, 1fr),
          row-gutter: 1em,
          gutter: 1em,
          align: left,
          [GIẢNG VIÊN HƯỚNG DẪN:], [#upper(project-metadata.supervisor-name)],
          [SINH VIÊN THỰC HIỆN:],
          [
            #for student in project-metadata.students [
              #upper(student.name) -- #student.id \
            ]
          ],
        )

        #v(1fr)
        #let today = datetime.today(offset: 7)
        TP. Hồ Chí Minh, ngày #today.day() tháng #today.month() năm
        #today.year()
      ],
    )
  }
}

#coverpage()
