#import "@preview/merman:0.7.0": mermaid
#import "@preview/tiago:0.1.0": render as tiago-render

#let diagram = mermaid.with(
  theme: "neutral",
  site-config: (
    look: "classic",
  ),
)

#let d2(source, ..args) = tiago-render(
  "vars: { d2-config: { theme-id: 1 } }\n" + source,
  engine: "elk",
  ..args,
)
