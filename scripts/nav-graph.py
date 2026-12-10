#!/usr/bin/env python3
"""
Screen navigation graph — draw the UI/UX Design Audit's graph (pipeline stage 3) as an SVG
**inside the audit document itself**, so the audit stays one file.

Screens are tall, phone-shaped rectangles on a grid; popups (bottom sheets, dialogs) are short
rectangles stacked directly below the screen they open from, so every position is aligned by column
and row.

In the audit (`audit-stage-3-design.md`) the spec lives in an HTML comment — invisible in the review
page — and the script writes the drawing right after it, between two marker comments:

    <!-- nav-graph
    { ...spec... }
    -->
    <!-- nav-graph:begin -->
    <svg ...>   <- generated; rewritten on every run
    <!-- nav-graph:end -->

Spec format (JSON):

    {
      "title": "Shared costs",                      // optional
      "screens": [{"id": "history", "title": "Shared costs\\nhistory", "status": "updated", "col": 1, "row": 0}],
      "popups":  [{"id": "actions", "title": "Split actions", "kind": "sheet", "status": "updated", "parent": "summary"}],
      "edges":   [{"from": "home", "to": "history", "label": "1 · Quick access: Shared"}]
    }

status: new | updated | removed | context (unchanged, shown for neighbourhood). kind: sheet | dialog.
col/row place a screen on the grid (0-based, left to right, top to bottom); popups take their parent's
column and stack below it in the order listed. An edge may start or end on a popup.

Usage:
    python3 scripts/nav-graph.py --embed AUDIT.md             # draw the spec comment into the audit
    python3 scripts/nav-graph.py SPEC.json [-o OUT.svg]       # stand-alone SVG file
"""

import argparse
import json
import re
import sys
from html import escape
from pathlib import Path

SCREEN_W, SCREEN_H = 132, 210
POPUP_W, POPUP_H = 132, 58
DIALOG_W = 108
COL_GAP, ROW_GAP, POPUP_GAP, MARGIN, LEGEND_H = 150, 56, 26, 36, 54
STATUSES = {
    "new": ("#dcfce7", "#15803d", "NEW"),
    "updated": ("#dbeafe", "#1d4ed8", "UPDATED"),
    "removed": ("#fee2e2", "#b91c1c", "REMOVED"),
    "context": ("#f1f5f9", "#94a3b8", ""),
}
KINDS = ("sheet", "dialog")


def fail(message):
    sys.exit(f"nav-graph: {message}")


SPEC_RE = re.compile(r"<!--\s*nav-graph\s*\n(.*?)-->", re.S)
BLOCK_RE = re.compile(r"<!-- nav-graph:begin -->.*?<!-- nav-graph:end -->", re.S)


def load(path):
    try:
        return validate(json.loads(Path(path).read_text(encoding="utf-8")), path)
    except (OSError, ValueError) as error:
        fail(f"cannot read {path}: {error}")


def validate(spec, path="spec"):
    ids = set()
    for kind in ("screens", "popups"):
        for item in spec.get(kind) or []:
            if not item.get("id") or not item.get("title"):
                fail(f"every {kind[:-1]} needs an id and a title: {item}")
            if item["id"] in ids:
                fail(f"duplicate id '{item['id']}'")
            ids.add(item["id"])
            if item.get("status", "context") not in STATUSES:
                fail(f"{item['id']}: status must be one of {', '.join(STATUSES)}")
    if not spec.get("screens"):
        fail("the spec needs at least one screen")
    taken = set()
    for s in spec["screens"]:
        if not isinstance(s.get("col"), int) or not isinstance(s.get("row"), int):
            fail(f"screen '{s['id']}' needs integer col and row")
        if (s["col"], s["row"]) in taken:
            fail(f"two screens share col {s['col']}, row {s['row']}")
        taken.add((s["col"], s["row"]))
    screens = {s["id"] for s in spec["screens"]}
    for p in spec.get("popups") or []:
        if p.get("parent") not in screens:
            fail(f"popup '{p['id']}' needs a parent that is a screen id")
        if p.get("kind", "sheet") not in KINDS:
            fail(f"popup '{p['id']}': kind must be one of {', '.join(KINDS)}")
    for e in spec.get("edges") or []:
        for end in ("from", "to"):
            if e.get(end) not in ids:
                fail(f"edge {e}: '{e.get(end)}' is not a screen or popup id")
    return spec


def embed(text):
    """Return the audit text with the drawing (re)generated right after its nav-graph spec comment."""
    found = SPEC_RE.search(text)
    if not found:
        fail("no <!-- nav-graph { ...spec... } --> comment found in the document")
    try:
        spec = validate(json.loads(found.group(1)), "nav-graph comment")
    except ValueError as error:
        fail(f"the nav-graph comment is not valid JSON: {error}")
    block = "<!-- nav-graph:begin -->\n" + render(spec).rstrip("\n") + "\n<!-- nav-graph:end -->"
    rest = text[found.end():]
    if rest.lstrip("\n").startswith("<!-- nav-graph:begin -->"):
        rest = BLOCK_RE.sub(lambda _: block, rest, count=1)
        return text[: found.end()] + rest
    return text[: found.end()] + "\n" + block + rest


def layout(spec):
    """Return {id: {x, y, w, h, kind, status, title, popup}} on the column/row grid."""
    popups = spec.get("popups") or []
    stack = {}
    for p in popups:
        stack.setdefault(p["parent"], []).append(p)
    rows = sorted({s["row"] for s in spec["screens"]})
    row_height = {}
    for r in rows:
        tallest = max((len(stack.get(s["id"], [])) for s in spec["screens"] if s["row"] == r), default=0)
        row_height[r] = SCREEN_H + (POPUP_GAP + tallest * (POPUP_H + POPUP_GAP) if tallest else 0)
    row_y, y = {}, MARGIN + LEGEND_H
    for r in rows:
        row_y[r] = y
        y += row_height[r] + ROW_GAP
    nodes = {}
    for s in spec["screens"]:
        x = MARGIN + s["col"] * (SCREEN_W + COL_GAP)
        nodes[s["id"]] = dict(x=x, y=row_y[s["row"]], w=SCREEN_W, h=SCREEN_H, popup=False,
                              status=s.get("status", "context"), title=s["title"])
        for k, p in enumerate(stack.get(s["id"], [])):
            w = DIALOG_W if p.get("kind") == "dialog" else POPUP_W
            nodes[p["id"]] = dict(x=x + (SCREEN_W - w) / 2, y=row_y[s["row"]] + SCREEN_H + POPUP_GAP + k * (POPUP_H + POPUP_GAP),
                                  w=w, h=POPUP_H, popup=True, kind=p.get("kind", "sheet"),
                                  status=p.get("status", "context"), title=p["title"], parent=s["id"])
    return nodes


def anchor_side(a, b):
    """Which side of node a an edge to node b leaves from (and, mirrored, enters b)."""
    if a.get("parent") == b.get("id") or b.get("parent") == a.get("id"):
        return None
    ax, bx = a["x"] + a["w"] / 2, b["x"] + b["w"] / 2
    if abs(ax - bx) < 1:
        return "bottom" if b["y"] > a["y"] else "top"
    return "right" if bx > ax else "left"


def edge_geometry(nodes, edges):
    """Straight/curved edges with the ports of a side spread evenly so arrows never share a point."""
    for k, v in nodes.items():
        v["id"] = k
    plans = []
    for e in edges:
        a, b = nodes[e["from"]], nodes[e["to"]]
        if b.get("parent") == a["id"]:
            sa, sb = "right", "right"
        elif a.get("parent") == b["id"]:
            sa, sb = "right", "right"
        elif a.get("parent") and a.get("parent") == b.get("parent"):
            sa, sb = ("bottom", "top") if b["y"] > a["y"] else ("top", "bottom")
        else:
            sa = anchor_side(a, b)
            sb = {"right": "left", "left": "right", "bottom": "top", "top": "bottom"}[sa]
        plans.append((e, a, b, sa, sb))
    ports = {}
    for i, (e, a, b, sa, sb) in enumerate(plans):
        ports.setdefault((a["id"], sa), []).append((b["y"] + b["h"] / 2, i, "start"))
        ports.setdefault((b["id"], sb), []).append((a["y"] + a["h"] / 2, i, "end"))
    where = {}
    for (node_id, side), items in ports.items():
        items.sort()
        n = nodes[node_id]
        for rank, (_, i, end) in enumerate(items, start=1):
            f = rank / (len(items) + 1)
            if side in ("left", "right"):
                where[(i, end)] = (n["x"] + (n["w"] if side == "right" else 0), n["y"] + n["h"] * f)
            else:
                where[(i, end)] = (n["x"] + n["w"] * f, n["y"] + (n["h"] if side == "bottom" else 0))
    return [(e, where[(i, "start")], where[(i, "end")], sa, sb, b["popup"], a, b) for i, (e, a, b, sa, sb) in enumerate(plans)]


def wrap(text, width):
    lines = []
    for part in text.split("\n"):
        line = ""
        for word in part.split():
            if line and len(line) + 1 + len(word) > width:
                lines.append(line)
                line = word
            else:
                line = f"{line} {word}".strip()
        lines.append(line)
    return lines


def text_block(cx, y, lines, size, weight="600", fill="#0f172a"):
    spans = "".join(f'<tspan x="{cx}" dy="{0 if i == 0 else size * 1.25:.1f}">{escape(l)}</tspan>' for i, l in enumerate(lines))
    return f'<text x="{cx}" y="{y}" text-anchor="middle" font-size="{size}" font-weight="{weight}" fill="{fill}">{spans}</text>'


def render(spec):
    nodes = layout(spec)
    geometry = edge_geometry(nodes, spec.get("edges") or [])
    width = max(n["x"] + n["w"] for n in nodes.values()) + MARGIN + (190 if any(n["popup"] for n in nodes.values()) else 0)
    height = max(n["y"] + n["h"] for n in nodes.values()) + MARGIN
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {width:.0f} {height:.0f}" width="{width:.0f}" height="{height:.0f}" style="max-width:100%;height:auto" '
           f'font-family="Inter, Helvetica, Arial, sans-serif" role="img" aria-label="{escape(spec.get("title") or "Screen navigation graph")}">',
           '<defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse">'
           '<path d="M0 0L10 5L0 10z" fill="#334155"/></marker></defs>',
           f'<rect width="{width:.0f}" height="{height:.0f}" fill="#ffffff"/>']
    if spec.get("title"):
        out.append(f'<text x="{MARGIN}" y="{MARGIN - 8}" font-size="16" font-weight="700" fill="#0f172a">{escape(spec["title"])}</text>')
    lx, ly = MARGIN, MARGIN + 12
    for label, (fill, stroke, _) in (("Updated", STATUSES["updated"]), ("New", STATUSES["new"]), ("Removed", STATUSES["removed"]), ("Unchanged (context)", STATUSES["context"])):
        out.append(f'<rect x="{lx}" y="{ly}" width="14" height="22" rx="3" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>'
                   f'<text x="{lx + 20}" y="{ly + 15}" font-size="12" fill="#334155">{label}</text>')
        lx += 20 + 7 * len(label) + 22
    out.append(f'<rect x="{lx}" y="{ly + 8}" width="30" height="12" rx="3" fill="#fff7ed" stroke="#c2410c" stroke-width="1.5"/>'
               f'<text x="{lx + 36}" y="{ly + 17}" font-size="12" fill="#334155">Sheet / dialog (below the screen that opens it)</text>')
    label_x = max([max(x1, x2) for _, (x1, _), (x2, _), sa, sb, _, a, b in geometry if sa == sb == "right" and (a["popup"] or b["popup"])] or [0]) + 22 + 14 * 3 + 12
    for rank, (e, (x1, y1), (x2, y2), sa, sb, to_popup, a, b) in enumerate(geometry):
        bracket = sa == sb == "right" and (a["popup"] or b["popup"])
        if bracket:
            xo = max(x1, x2) + 22 + 14 * (rank % 4)
            d = f"M{x1:.1f} {y1:.1f} H{xo:.1f} V{y2:.1f} H{x2 + 1:.1f}"
        else:
            dx = 0.5 * (x2 - x1) if sa in ("left", "right") else 0
            dy = 0.5 * (y2 - y1) if sa in ("top", "bottom") else 0
            d = f"M{x1:.1f} {y1:.1f} C{x1 + dx:.1f} {y1 + dy:.1f} {x2 - dx:.1f} {y2 - dy:.1f} {x2:.1f} {y2:.1f}"
        dotted = ' stroke-dasharray="5 4"' if (to_popup or a["popup"]) else ""
        marker = 'marker-end="url(#arrow)"' if not bracket else 'marker-end="url(#arrow)"'
        out.append(f'<path d="{d}" fill="none" stroke="#334155" stroke-width="1.6"{dotted} {marker}/>')
        if bracket and e.get("label"):
            lines = wrap(e["label"], 18)
            out.append(text_block(f"{label_x:.1f}", f"{y2 + 4:.1f}", lines, 11, "500", "#334155").replace('text-anchor="middle"', 'text-anchor="start"'))
        elif e.get("label"):
            mx, my = (x1 + x2) / 2, (y1 + y2) / 2
            if sa in ("top", "bottom"):
                mx += 6 + 3.6 * min(len(e["label"]), 22)
            lines = wrap(e["label"], 22)
            bw, bh = 5.8 * max(len(l) for l in lines) + 10, 15 * len(lines) + 4
            out.append(f'<rect x="{mx - bw / 2:.1f}" y="{my - bh / 2:.1f}" width="{bw}" height="{bh}" rx="4" fill="#ffffff" fill-opacity="0.92"/>')
            out.append(text_block(f"{mx:.1f}", f"{my - bh / 2 + 14:.1f}", lines, 11, "500", "#334155"))
    for n in nodes.values():
        fill, stroke, badge = STATUSES[n["status"]]
        if n["popup"]:
            fill, stroke = ("#fff7ed", "#c2410c") if n["status"] == "context" else (fill, stroke)
        dash = ' stroke-dasharray="6 4"' if n["status"] == "removed" else ""
        out.append(f'<rect x="{n["x"]:.1f}" y="{n["y"]:.1f}" width="{n["w"]}" height="{n["h"]}" rx="{8 if n["popup"] else 14}" fill="{fill}" stroke="{stroke}" stroke-width="2"{dash}/>')
        cx = n["x"] + n["w"] / 2
        if n["popup"]:
            out.append(f'<text x="{cx:.1f}" y="{n["y"] + 15:.1f}" text-anchor="middle" font-size="10" fill="#9a3412">{n["kind"].upper()}</text>')
            out.append(text_block(f"{cx:.1f}", f"{n['y'] + 32:.1f}", wrap(n["title"], 17)[:2], 12))
        else:
            out.append(f'<rect x="{n["x"] + 10:.1f}" y="{n["y"] + 10:.1f}" width="{n["w"] - 20}" height="6" rx="3" fill="{stroke}" fill-opacity="0.25"/>')
            out.append(text_block(f"{cx:.1f}", f"{n['y'] + 44:.1f}", wrap(n["title"], 15), 14))
        if badge:
            by = n["y"] + n["h"] - 12
            out.append(f'<text x="{cx:.1f}" y="{by:.1f}" text-anchor="middle" font-size="10" font-weight="700" fill="{stroke}">{badge}</text>')
    out.append("</svg>")
    return "\n".join(out) + "\n"


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    ap.add_argument("spec", help="spec .json file, or with --embed the audit .md")
    ap.add_argument("-o", "--out")
    ap.add_argument("--embed", action="store_true", help="draw the graph inside the audit document")
    args = ap.parse_args()
    if args.embed:
        path = Path(args.spec)
        path.write_text(embed(path.read_text(encoding="utf-8")), encoding="utf-8")
        print(f"nav-graph: embedded the graph in {path}")
        return
    svg = render(load(args.spec))
    out = Path(args.out) if args.out else Path(args.spec).with_suffix(".svg")
    out.write_text(svg, encoding="utf-8")
    print(f"nav-graph: wrote {out}")


if __name__ == "__main__":
    main()
