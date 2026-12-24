#!/usr/bin/env python3
"""
External interaction diagram — draw what a change does to everything **outside the app binary**
(pipeline stage 3) as an SVG at the top of the Technical Solution Audit, so the reviewer sees the
impact at a glance: stored data, preferences, files, backup format, network requests and responses,
push messages and the Android system.

The app is one box on the left. Each outside surface the change touches is a card on the right, with
what is added, changed or removed there and what happens to people who already use the app. Surfaces
the change does not touch are listed at the bottom. Every surface must be declared one way or the
other, so "not touched" is a checked statement and never an omission.

In the audit (`audit-stage-3.md`) the spec lives in an HTML comment — invisible in the review page —
and the script writes the drawing right after it, between two marker comments:

    <!-- interaction-graph
    { ...spec... }
    -->
    <!-- interaction-graph:begin -->
    <svg ...>   <- generated; rewritten on every run
    <!-- interaction-graph:end -->

Spec format (JSON):

    {
      "app": "Your profile",                        // what changes inside the app, in a few words
      "changes": [
        {"surface": "database",
         "name": "Encrypted database, version 2 → 3",   // optional: which one
         "direction": "both",                       // out: app writes/sends · in: app reads/receives · both
         "compatibility": "migration",              // safe | migration | breaking
         "note": "Existing records are kept.",      // what happens to existing installs and data
         "items": [{"change": "added", "text": "table profile (name, picture)"}]},
        {"surface": "network", "name": "GET /files", "direction": "both", "compatibility": "safe",
         "note": "…",
         "items": [{"change": "changed", "part": "response", "text": "size: text → number"}]}
      ],
      "unchanged": ["preferences", "files", "backup", "push", "system"]
    }

surface: database | preferences | files | backup | network | push | system. The same surface may
appear in more than one change (two endpoints). change: added | changed | removed. A network item
names its part: endpoint | request | response. "changes" may be empty: the diagram then says that
nothing outside the app changes.

Usage:
    python3 scripts/interaction-graph.py --embed AUDIT.md          # draw the spec comment into the audit
    python3 scripts/interaction-graph.py SPEC.json [-o OUT.svg]    # stand-alone SVG file
"""

import argparse
import json
import re
import sys
import textwrap
from html import escape
from pathlib import Path

SURFACES = {
    "database": ("Database schema", "writes", "reads"),
    "preferences": ("Shared preferences & keys", "writes", "reads"),
    "files": ("Files on the device", "writes", "reads"),
    "backup": ("Export & import format", "exports", "imports"),
    "network": ("Network API", "request", "response"),
    "push": ("Push messages", "registers", "receives"),
    "system": ("Android system & other apps", "calls", "is called"),
}
DIRECTIONS = ("out", "in", "both")
COMPATIBILITY = {
    "safe": ("#f0fdf4", "#15803d", "SAFE"),
    "migration": ("#fffbeb", "#b45309", "NEEDS MIGRATION"),
    "breaking": ("#fef2f2", "#b91c1c", "BREAKING"),
}
CHANGES = {"added": ("+", "#15803d"), "changed": ("~", "#1d4ed8"), "removed": ("−", "#b91c1c")}
NETWORK_PARTS = ("endpoint", "request", "response")

INK, MUTED, LINE = "#0f172a", "#475569", "#94a3b8"
MARGIN, APP_W, ARROW_W, CARD_W, CARD_GAP = 24, 170, 130, 600, 18
WIDTH = MARGIN * 2 + APP_W + ARROW_W + CARD_W
CARD_X = MARGIN + APP_W + ARROW_W
LINE_H, HEAD_H, STRIP_H = 18, 40, 60
ITEM_CHARS, NOTE_CHARS, NAME_CHARS = 78, 82, 82

SPEC_RE = re.compile(r"<!--\s*interaction-graph\s*\n(.*?)-->", re.S)
BLOCK_RE = re.compile(r"<!-- interaction-graph:begin -->.*?<!-- interaction-graph:end -->", re.S)


def fail(message):
    sys.exit(f"interaction-graph: {message}")


def one_of(value, allowed, where):
    if value not in allowed:
        fail(f"{where} must be one of {', '.join(allowed)}, not {value!r}")


def validate(spec):
    if not isinstance(spec, dict) or not str(spec.get("app") or "").strip():
        fail('the spec needs "app": what changes inside the app, in a few words')
    if not isinstance(spec.get("changes"), list) or not isinstance(spec.get("unchanged"), list):
        fail('the spec needs the lists "changes" and "unchanged" (either may be empty)')
    for change in spec["changes"]:
        surface = change.get("surface")
        one_of(surface, SURFACES, "surface")
        one_of(change.get("direction"), DIRECTIONS, f"{surface}: direction")
        one_of(change.get("compatibility"), COMPATIBILITY, f"{surface}: compatibility")
        if not str(change.get("note") or "").strip():
            fail(f"{surface}: needs a note — what happens to existing installs and data")
        if not change.get("items"):
            fail(f"{surface}: needs at least one item; a surface with none belongs in \"unchanged\"")
        for item in change["items"]:
            one_of(item.get("change"), CHANGES, f"{surface}: item change")
            if not str(item.get("text") or "").strip():
                fail(f"{surface}: every item needs a text")
            if surface == "network":
                one_of(item.get("part"), NETWORK_PARTS, "network: item part")
    for surface in spec["unchanged"]:
        one_of(surface, SURFACES, "unchanged surface")
    changed = {change["surface"] for change in spec["changes"]}
    both = sorted(changed & set(spec["unchanged"]))
    if both:
        fail(f"listed as changed and unchanged: {', '.join(both)}")
    missing = [s for s in SURFACES if s not in changed and s not in spec["unchanged"]]
    if missing:
        fail(f"not declared: {', '.join(missing)} — check each one, then add it to \"changes\" or \"unchanged\"")
    return spec


def parse(text, source):
    try:
        return validate(json.loads(text))
    except ValueError as error:
        fail(f"{source} is not valid JSON: {error}")


def summary(spec):
    changes = spec["changes"]
    if not changes:
        return "Nothing outside the app changes"
    count = len({c["surface"] for c in changes})
    parts = [f"{count} of {len(SURFACES)} outside surfaces change{'s' if count == 1 else ''}"]
    for level, words in (("breaking", "breaking"), ("migration", "needing a migration")):
        number = sum(c["compatibility"] == level for c in changes)
        if number:
            parts.append(f"{number} {words}")
    if len(parts) == 1:
        parts.append("all safe for existing installs")
    return " · ".join(parts)


def text(x, y, value, size=12, weight="400", fill=INK, anchor="start"):
    return (f'<text x="{x:.0f}" y="{y:.0f}" font-size="{size}" font-weight="{weight}" fill="{fill}" '
            f'text-anchor="{anchor}">{escape(value)}</text>')


def card_lines(change):
    """The card's body as (kind, marker colour, marker, line) rows, already wrapped."""
    rows = [("name", MUTED, "", line) for line in textwrap.wrap(change.get("name") or "", NAME_CHARS)]
    for item in change["items"]:
        marker, colour = CHANGES[item["change"]]
        prefix = f"{item['part'].capitalize()}: " if change["surface"] == "network" else ""
        for i, line in enumerate(textwrap.wrap(prefix + item["text"], ITEM_CHARS)):
            rows.append(("item", colour, "" if i else marker, line))
    rows += [("note", MUTED, "", line) for line in textwrap.wrap("Existing users: " + change["note"], NOTE_CHARS)]
    return rows


def card(change, y):
    fill, stroke, label = COMPATIBILITY[change["compatibility"]]
    rows = card_lines(change)
    height = HEAD_H + LINE_H * len(rows) + 8
    pill = 7 * len(label) + 18
    out = [f'<rect x="{CARD_X}" y="{y}" width="{CARD_W}" height="{height}" rx="10" fill="{fill}" stroke="{stroke}" stroke-width="2"/>',
           text(CARD_X + 14, y + 24, SURFACES[change["surface"]][0], 15, "700"),
           f'<rect x="{CARD_X + CARD_W - pill - 12}" y="{y + 10}" width="{pill}" height="20" rx="10" fill="{stroke}"/>',
           text(CARD_X + CARD_W - pill / 2 - 12, y + 24, label, 10, "700", "#ffffff", "middle")]
    for i, (kind, colour, marker, line) in enumerate(rows):
        base = y + HEAD_H + LINE_H * i + 8
        if marker:
            out.append(text(CARD_X + 16, base, marker, 15, "700", colour))
        out.append(text(CARD_X + (34 if kind == "item" else 14), base, line, 12, "400", INK if kind == "item" else MUTED))
    return out, height


def arrow(change, y):
    _, stroke, _ = COMPATIBILITY[change["compatibility"]]
    _, out_word, in_word = SURFACES[change["surface"]]
    direction, x1, x2 = change["direction"], MARGIN + APP_W + 4, CARD_X - 5
    out = [f'<path d="M{x1} {y}H{x2}" fill="none" stroke="{stroke}" stroke-width="2"/>']
    head = lambda x, d: f'<path d="M{x} {y}l{-9 * d} -5v10z" fill="{stroke}"/>'
    middle = (x1 + x2) / 2
    if direction in ("out", "both"):
        out += [head(x2, 1), text(middle, y - 7, f"{out_word} →", 11, "600", MUTED, "middle")]
    if direction in ("in", "both"):
        out += [head(x1, -1), text(middle, y + 16, f"← {in_word}", 11, "600", MUTED, "middle")]
    return out


def render(spec):
    top, y, body = 92, 92, []
    for change in spec["changes"]:
        drawn, height = card(change, y)
        body += drawn + arrow(change, y + height // 2)
        y += height + CARD_GAP
    if spec["changes"]:
        lines = textwrap.wrap(spec["app"], 20)
        bottom = max(y - CARD_GAP, top + 70 + 17 * len(lines))
        middle = (top + bottom) / 2 - 17 * len(lines) / 2
        body += [f'<rect x="{MARGIN}" y="{top}" width="{APP_W}" height="{bottom - top}" rx="14" fill="#e0f2fe" stroke="#01579b" stroke-width="2"/>',
                 text(MARGIN + APP_W / 2, middle, "Pro Expense app", 15, "700", "#01579b", "middle")]
        body += [text(MARGIN + APP_W / 2, middle + 22 + 17 * i, line, 12, "400", INK, "middle") for i, line in enumerate(lines)]
        y = bottom + CARD_GAP
    names = [SURFACES[s][0] for s in SURFACES if s in spec["unchanged"]]
    if names:
        lines = textwrap.wrap("  ·  ".join(names), 135)
        height = STRIP_H + LINE_H * (len(lines) - 1)
        body += [f'<rect x="{MARGIN}" y="{y}" width="{WIDTH - 2 * MARGIN}" height="{height}" rx="10" fill="#f8fafc" stroke="{LINE}" stroke-width="1.5" stroke-dasharray="5 4"/>',
                 text(MARGIN + 14, y + 22, "Checked, not touched", 12, "700", MUTED)]
        body += [text(MARGIN + 14, y + 43 + LINE_H * i, line, 12, "400", MUTED) for i, line in enumerate(lines)]
        y += height
    height = y + MARGIN
    head = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {height}" width="{WIDTH}" height="{height}" style="max-width:100%;height:auto" '
            f'font-family="Inter, Helvetica, Arial, sans-serif" role="img" aria-label="{escape("External interactions: " + summary(spec))}">',
            f'<rect width="{WIDTH}" height="{height}" fill="#ffffff"/>',
            text(MARGIN, 34, summary(spec), 18, "700")]
    if spec["changes"]:
        x = MARGIN
        for change, (marker, colour) in CHANGES.items():
            head += [text(x, 64, marker, 15, "700", colour), text(x + 14, 64, change, 12, "400", MUTED)]
            x += 84
    else:
        head.append(text(MARGIN, 64, f"Inside the app only: {textwrap.shorten(spec['app'], 110, placeholder='…')}", 12, "400", MUTED))
    return "\n".join(head + body + ["</svg>"]) + "\n"


def embed(document):
    """Return the audit text with the drawing (re)generated right after its spec comment."""
    found = SPEC_RE.search(document)
    if not found:
        fail("no <!-- interaction-graph { ...spec... } --> comment found in the document")
    spec = parse(found.group(1), "the interaction-graph comment")
    block = "<!-- interaction-graph:begin -->\n" + render(spec) + "<!-- interaction-graph:end -->"
    before, rest = document[:found.end()], document[found.end():]
    if rest.lstrip("\n").startswith("<!-- interaction-graph:begin -->"):
        return before + BLOCK_RE.sub(lambda _: block, rest, count=1)
    return before + "\n" + block + rest


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("spec", help="spec .json file, or with --embed the audit .md")
    parser.add_argument("-o", "--out")
    parser.add_argument("--embed", action="store_true", help="draw the diagram inside the audit document")
    args = parser.parse_args()
    path = Path(args.spec)
    try:
        source = path.read_text(encoding="utf-8")
    except OSError as error:
        fail(f"cannot read {path}: {error}")
    if args.embed:
        path.write_text(embed(source), encoding="utf-8")
        print(f"interaction-graph: embedded the diagram in {path}")
        return
    out = Path(args.out) if args.out else path.with_suffix(".svg")
    out.write_text(render(parse(source, str(path))), encoding="utf-8")
    print(f"interaction-graph: wrote {out}")


if __name__ == "__main__":
    main()
