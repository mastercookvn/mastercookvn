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
    "Use Case ID": id,
    "Use Case Name": name,
    "Description": description,
    "Actors": actors,
    "Priority": priority,
    "Trigger": trigger,
    "Preconditions": pre-conditions,
    "Postconditions": post-conditions,
    "Basic Flow": basic-flow,
    "Alternative Flow": alternate-flow,
    "Exception Flow": exception-flow,
    "Forms": forms,
    "Business Rules": business-rules,
    "Non-functional Requirements": nf-requirements,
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
    table.header([*Field*], [*Content*]),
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
