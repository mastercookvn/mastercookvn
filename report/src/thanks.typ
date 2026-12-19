#import "./lib/metadata.typ": project-metadata

#heading(numbering: none, outlined: false)[Lời cảm ơn]

Trong quá trình thực hiện đề tài "#project-metadata.vietnamese-report-title",
nhóm đã nhận được sự hướng dẫn và hỗ trợ quý báu từ quý thầy cô và những người
đồng hành.

Chúng em xin chân thành cảm ơn #project-metadata.supervisor-name, giảng viên
hướng dẫn, đã định hướng và góp ý cho nhóm trong quá trình thực hiện đồ án.
Những ý kiến của cô giúp nhóm xem xét bài toán và từng bước hoàn thiện đề tài.

Nhóm cũng xin gửi lời cảm ơn đến quý thầy cô Khoa Công nghệ Phần mềm, Trường Đại
học Công nghệ Thông tin, Đại học Quốc gia Thành phố Hồ Chí Minh, đã trang bị
kiến thức và tạo điều kiện học tập để chúng em vận dụng vào đồ án.

Do kiến thức và kinh nghiệm còn hạn chế, báo cáo và hệ thống khó tránh khỏi
thiếu sót. Nhóm mong nhận được những ý kiến đóng góp của quý thầy cô để tiếp tục
hoàn thiện đề tài.

#v(1em)

#align(right)[
  #emph[
    TP. Hồ Chí Minh,
    #datetime.today(offset: 7).display("ngày [day] tháng [month] năm [year]")
  ] \
  #v(0.5em)
  #box(align(left)[
    *Nhóm sinh viên thực hiện:*
    #for student in project-metadata.students [
      #linebreak()
      #student.name -- #student.id
    ]
  ])
]
