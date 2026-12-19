#!/usr/bin/env python3
"""Generate or check the static physical-schema graph; never runs migrations."""

import argparse
import json
import re
import subprocess
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[3]
MIGRATIONS = ROOT / "backend/src/main/resources/db/migration"
OUTPUT = HERE / "schema.json"
IDENT = r"[a-z_][a-z_0-9]*"


def split_top_level(text):
    parts = []
    start = depth = 0
    quoted = False
    i = 0
    while i < len(text):
        char = text[i]
        if char == "'":
            if quoted and i + 1 < len(text) and text[i + 1] == "'":
                i += 2
                continue
            quoted = not quoted
        elif not quoted:
            if char == "(":
                depth += 1
            elif char == ")":
                depth -= 1
            elif char == "," and depth == 0:
                parts.append(text[start:i].strip())
                start = i + 1
        i += 1
    if depth or quoted:
        raise ValueError("unbalanced SQL")
    parts.append(text[start:].strip())
    return parts


def schema():
    tables = {}
    alters = []
    reference_count = 0
    for path in sorted(MIGRATIONS.glob("*.sql")):
        sql = re.sub(r"--[^\n]*", "", path.read_text()).lower()
        reference_count += len(re.findall(r"\breferences\b", sql))
        for statement in sql.split(";"):
            statement = statement.strip()
            if re.match(r"(?:drop|rename)\s+table\b", statement):
                raise ValueError(
                    f"review destructive table change: {path.name}: {statement}"
                )
            create = re.fullmatch(
                rf"create\s+table\s+({IDENT})\s*\((.*)\)", statement, re.S
            )
            alter = re.match(rf"alter\s+table\s+({IDENT})\s+(.*)", statement, re.S)
            if create:
                name, body = create.groups()
                if name in tables:
                    raise ValueError(f"duplicate table: {name}")
                tables[name] = {"columns": {}, "primary": []}
                for item in split_top_level(body):
                    primary = re.fullmatch(r"primary\s+key\s*\(([^)]+)\)", item)
                    if primary:
                        tables[name]["primary"].extend(
                            c.strip() for c in primary[1].split(",")
                        )
                    elif re.match(r"(?:constraint|foreign|unique|check)\b", item):
                        if re.search(r"\breferences\b", item):
                            raise ValueError(
                                f"unsupported table reference: {name}: {item}"
                            )
                    else:
                        add_column(tables[name], item, name)
            elif alter:
                alters.append((alter[1], alter[2]))
    for name, body in alters:
        if name not in tables:
            raise ValueError(f"ALTER of unknown table: {name}")
        for item in split_top_level(body):
            add = re.match(r"add\s+(?:column\s+)?(.+)", item, re.S)
            if (
                add
                and re.match(rf"{IDENT}\s+", add[1])
                and not re.match(
                    r"(?:check|constraint|primary|foreign|unique)\b", add[1]
                )
            ):
                add_column(tables[name], add[1], name)
            elif re.search(r"\breferences\b|\bprimary\s+key\b", item):
                raise ValueError(f"unsupported ALTER key: {name}: {item}")
            elif re.search(r"\b(?:drop|rename)\s+(?:column|constraint|to)\b", item):
                raise ValueError(f"review destructive ALTER: {name}: {item}")

    nodes, edges = [], []
    for name, table in sorted(tables.items()):
        cols = []
        for col, data in table["columns"].items():
            pk = col in table["primary"] or data["primary"]
            if pk or data["target"]:
                entry = {"name": col, "type": data["type"], "pk": pk}
                if data["target"]:
                    target, target_col = data["target"]
                    if target not in tables:
                        raise ValueError(f"unknown target {target}")
                    if target_col is None:
                        primary = [
                            c
                            for c, d in tables[target]["columns"].items()
                            if d["primary"] or c in tables[target]["primary"]
                        ]
                        if len(primary) != 1:
                            raise ValueError(f"ambiguous target key: {target}")
                        target_col = primary[0]
                    if target_col not in tables[target]["columns"]:
                        raise ValueError(
                            f"unknown target column: {target}.{target_col}"
                        )
                    entry["target"] = f"{target}.{target_col}"
                    edges.append(
                        {
                            "source": name,
                            "column": col,
                            "target": target,
                            "target_column": target_col,
                        }
                    )
                cols.append(entry)
        if not cols:
            raise ValueError(f"no keys in {name}")
        nodes.append({"id": name, "columns": cols})
    if len(edges) != reference_count:
        raise ValueError(f"found {len(edges)} references, expected {reference_count}")
    return nodes, edges


def add_column(table, definition, name):
    match = re.match(rf"({IDENT})\s+({IDENT}(?:\s*\([^)]*\))?)", definition)
    if not match:
        raise ValueError(f"unsupported column: {name}: {definition}")
    col, typ = match.groups()
    if col in table["columns"]:
        raise ValueError(f"duplicate column: {name}.{col}")
    ref = re.search(rf"\breferences\s+({IDENT})(?:\s*\(\s*({IDENT})\s*\))?", definition)
    table["columns"][col] = {
        "type": re.sub(r"\s+", "", typ),
        "primary": bool(re.search(r"\bprimary\s+key\b", definition)),
        "target": ref.groups() if ref else None,
    }


def layout(nodes, edges):
    lines = [
        "digraph schema {",
        "graph [rankdir=LR, splines=true, overlap=false, nodesep=0.35, ranksep=0.7];",
        'node [shape=record, fontname="DejaVu Sans Mono", fontsize=10, margin="0.12,0.08"];',
        "edge [arrowsize=0.5];",
    ]
    for node in nodes:
        fields = []
        for i, col in enumerate(node["columns"]):
            keys = ("PK " if col["pk"] else "") + ("FK " if "target" in col else "")
            target = f" → {col['target']}" if "target" in col else ""
            fields.append(f"<p{i}> {keys}{col['name']} : {col['type']}{target}\\l")
        label = "{" + node["id"] + "|" + "|".join(fields) + "}"
        lines.append(f'{node["id"]} [label="{label}"];')
    node_map = {node["id"]: node for node in nodes}
    for i, edge in enumerate(edges):
        cols = node_map[edge["source"]]["columns"]
        port = next(j for j, col in enumerate(cols) if col["name"] == edge["column"])
        lines.append(f'{edge["source"]}:p{port} -> {edge["target"]} [id="edge{i}"];')
    lines.append("}")
    result = subprocess.run(
        ["dot", "-Tjson"],
        input="\n".join(lines),
        text=True,
        capture_output=True,
    )
    if result.returncode or result.stderr:
        raise RuntimeError(result.stderr)
    graph = json.loads(result.stdout)
    objects = {obj["name"]: obj for obj in graph["objects"]}
    for node in nodes:
        obj = objects[node["id"]]
        node["pos"] = [float(v) for v in obj["pos"].split(",")]
        node["width"] = float(obj["width"]) * 72
        node["height"] = float(obj["height"]) * 72
    for item in graph["edges"]:
        edge = edges[int(item["id"][4:])]
        edge["spline"] = item["pos"]
    bounds = [float(v) for v in graph["bb"].split(",")]
    for edge in edges:
        for point in edge["spline"].split():
            x, y = map(float, point.removeprefix("e,").removeprefix("s,").split(","))
            bounds = [
                min(bounds[0], x),
                min(bounds[1], y),
                max(bounds[2], x),
                max(bounds[3], y),
            ]
    return {
        "bounds": bounds,
        "nodes": nodes,
        "edges": edges,
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    nodes, edges = schema()
    if args.check:
        data = json.loads(OUTPUT.read_text())
        saved_nodes = [
            {k: v for k, v in n.items() if k in ("id", "columns")}
            for n in data["nodes"]
        ]
        saved_edges = [
            {k: v for k, v in e.items() if k != "spline"} for e in data["edges"]
        ]
        if nodes != saved_nodes or edges != saved_edges:
            raise SystemExit("schema.json does not match migration keys and references")
        if any(
            not n.get("pos") or not n.get("width") or not n.get("height")
            for n in data["nodes"]
        ):
            raise SystemExit("missing node geometry")
        if any(not e.get("spline") for e in data["edges"]):
            raise SystemExit("missing edge geometry")
        bounds = data["bounds"]
        for node in data["nodes"]:
            x, y = node["pos"]
            if not (
                bounds[0] - 0.1
                <= x - node["width"] / 2
                <= x + node["width"] / 2
                <= bounds[2] + 0.1
                and bounds[1] - 0.1
                <= y - node["height"] / 2
                <= y + node["height"] / 2
                <= bounds[3] + 0.1
            ):
                raise SystemExit(f"node outside graph bounds: {node['id']}")
        for edge in data["edges"]:
            for point in edge["spline"].split():
                xy = point.removeprefix("e,").removeprefix("s,").split(",")
                if len(xy) != 2:
                    raise SystemExit(f"invalid spline point: {point}")
                x, y = map(float, xy)
                if not bounds[0] <= x <= bounds[2] or not bounds[1] <= y <= bounds[3]:
                    raise SystemExit(f"spline outside graph bounds: {point}")
    else:
        data = layout(nodes, edges)
        OUTPUT.write_text(
            json.dumps(data, separators=(",", ":"), ensure_ascii=False) + "\n"
        )
    print(
        f"{len(nodes)} tables, {len(edges)} references; graph bounds {data['bounds']}"
    )


if __name__ == "__main__":
    main()
