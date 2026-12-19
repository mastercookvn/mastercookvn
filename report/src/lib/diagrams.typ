#import "@preview/merman:0.7.0": mermaid
#import "@preview/tiago:0.1.0": render as tiago-render

#let diagram = mermaid.with(
  theme: "redux-color",
  site-config: (
    look: "classic",
    flowchart: (curve: "linear"),
  ),
)

#let d2 = tiago-render.with(engine: "elk")
