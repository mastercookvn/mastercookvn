# MastercookVN Report

- Written in Vietnamese

## Tech

- Typst
  - Context7: `websites/typst_app`
- Justfile for task running (build)
- Mermaid using typst merman
  - Docs: <https://raw.githubusercontent.com/Latias94/merman/refs/heads/main/docs/README.md>
  - The published Merman 0.7.0 Typst plugin does not include ELK; use Shoal instead.
- D2 using typst tiago
  - Docs: <https://typst.app/universe/package/tiago/>
- No codegraph support

## Rules

- Follow layout in [LAYOUT.md](./LAYOUT.md)
- No range documented, always explicit for BR - Business Rule, TS - Tham số/Parameter, QĐ - Quy định, BM - Biểu mẫu, use `@` reference
  - No worry about static number in the docs' markdowns
- Always follow ../docs/, docs is the source of truth. If have any conflict, new, notify human
- Do not mix Vietnamese with English, only keep English for specific English in Software Engineering that should not be used in Vietnamese causing confusion
- Should use context7 or web search for more exact information, before writing the report
- Reference in [ref.bib](./src/ref.bib)
  - For <https://mastercookvn.github.io/mastercookvn/> just one reference, no child pages
- If commit, use `typstyle` cli to format first
- Use conventional commit
- Prefer auto and 1fr for column width in tables when not necessary to specify exact width
