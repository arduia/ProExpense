#!/usr/bin/env python3
"""Keeps every screen spec tied to its approved design and to the screenshots that implement it.

Each spec in design-system-spec/screens/ has a ``## States`` table. Its image cells hold the
approved mockups; an optional ``Implementation`` column names the Roborazzi baselines that render
the same state, as ``Class.method`` in backticks (several per cell are fine), or ``—`` followed
by the reason no baseline exists.

  --check            fail when a spec points at a design image that is not committed, or an
                     Implementation cell names a baseline that does not exist or gives no reason
  --base REF         also fail when a spec changed since REF has no Implementation column
  --require SPEC     also fail when SPEC (a file name such as 23-plan-event.md) has no such column
  --html DIR         write DIR/index.html: each state's mockups beside its rendered baselines,
                     for the side-by-side review before push

Exit code 1 on any problem; the problems are printed one per line.
"""

from __future__ import annotations

import argparse
import html
import re
import shutil
import subprocess
import sys
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SPECS = Path("design-system-spec/screens")
BASELINES = Path("app/src/test/screenshots")
IMAGE = re.compile(r"!\[[^\]]*\]\(([^)]+\.png)\)")
BASELINE_NAME = re.compile(r"`([A-Za-z0-9_]+\.[A-Za-z0-9_]+)`")
NO_BASELINE = ("—", "-")


@dataclass
class StateRow:
    spec: str
    state: str
    mockups: list[str]
    implementation: str | None
    baselines: list[str] = field(default_factory=list)


@dataclass
class Spec:
    name: str
    has_mapping: bool
    rows: list[StateRow]
    images: list[str]


def split_row(line: str) -> list[str]:
    cells = line.strip().strip("|").split("|")
    return [c.strip() for c in cells]


def parse_spec(path: Path) -> Spec:
    text = path.read_text(encoding="utf-8")
    images = IMAGE.findall(text)
    rows: list[StateRow] = []
    has_mapping = False
    lines = text.splitlines()
    in_states = False
    mapped = False
    header: list[str] | None = None
    for line in lines:
        if line.startswith("## "):
            in_states = line.strip().lower() == "## states"
            header = None
            continue
        if in_states and line.startswith("### "):
            header = None
            continue
        if not in_states or not line.lstrip().startswith("|"):
            continue
        cells = split_row(line)
        if header is None:
            header = [c.lower() for c in cells]
            mapped = "implementation" in header
            has_mapping = has_mapping or mapped
            continue
        if all(set(c) <= set("-: ") for c in cells):
            continue
        impl_index = header.index("implementation") if mapped else None
        impl = cells[impl_index] if impl_index is not None and impl_index < len(cells) else None
        mockups = [m for i, c in enumerate(cells) if i != impl_index for m in IMAGE.findall(c)]
        rows.append(StateRow(path.name, cells[0], mockups, impl))
    return Spec(path.name, has_mapping, rows, images)


def find_baseline(root: Path, name: str) -> Path | None:
    matches = sorted((root / BASELINES).glob(f"*.{name}.png"))
    return matches[0] if matches else None


def check(root: Path, specs: list[Spec], required: set[str]) -> list[str]:
    problems: list[str] = []
    for spec in specs:
        base = root / SPECS
        for ref in spec.images:
            if not (base / ref).resolve().is_file():
                problems.append(f"{spec.name}: design image {ref} is not committed")
        if spec.name in required and not spec.has_mapping:
            problems.append(f"{spec.name}: the States table has no Implementation column")
        for row in spec.rows:
            if row.implementation is None:
                continue
            names = BASELINE_NAME.findall(row.implementation)
            if not names:
                reason = row.implementation.lstrip("".join(NO_BASELINE)).strip()
                if not row.implementation.startswith(NO_BASELINE) or not reason:
                    problems.append(
                        f"{spec.name}: state '{row.state}' names no baseline and gives no reason (— reason)",
                    )
                continue
            for name in names:
                found = find_baseline(root, name)
                if found is None:
                    problems.append(f"{spec.name}: state '{row.state}' names {name}, which has no baseline")
                else:
                    row.baselines.append(str(found.relative_to(root)))
    return problems


def changed_specs(root: Path, base: str) -> set[str]:
    out = subprocess.run(
        ["git", "diff", "--name-only", f"{base}...HEAD", "--", str(SPECS)],
        cwd=root,
        capture_output=True,
        text=True,
        check=True,
    ).stdout
    return {Path(p).name for p in out.split() if p.endswith(".md") and Path(p).name != "README.md"}


def write_html(root: Path, specs: list[Spec], out: Path) -> Path:
    images = out / "img"
    images.mkdir(parents=True, exist_ok=True)

    def copy(src: Path) -> str:
        dest = images / src.name
        shutil.copyfile(src, dest)
        return f"img/{src.name}"

    parts = [
        "<!DOCTYPE html><html><head><meta charset='utf-8'><title>Design vs implementation</title>",
        "<style>body{font-family:system-ui,sans-serif;margin:24px;background:#f4f4f4;color:#222}"
        "h2{margin-top:40px}section{background:#fff;border-radius:12px;padding:16px;margin:12px 0}"
        ".pair{display:flex;gap:24px;flex-wrap:wrap}.col{display:flex;flex-direction:column;gap:6px}"
        ".col img{width:280px;border:1px solid #ddd;border-radius:8px}.label{font-size:12px;color:#666}"
        ".none{color:#a15c00}</style></head><body><h1>Design vs implementation</h1>",
        "<p>Each state of each spec: the approved mockups on the left, the rendered baselines on the right. "
        "Compare element by element; a difference is fixed or listed as a design deviation.</p>",
    ]
    for spec in specs:
        if not spec.has_mapping:
            continue
        parts.append(f"<h2>{html.escape(spec.name)}</h2>")
        for row in spec.rows:
            parts.append(f"<section><h3>{html.escape(row.state)}</h3><div class='pair'>")
            for ref in row.mockups:
                src = (root / SPECS / ref).resolve()
                if src.is_file():
                    parts.append(
                        f"<div class='col'><span class='label'>design · {html.escape(src.name)}</span>"
                        f"<img src='{copy(src)}'></div>",
                    )
            for rel in row.baselines:
                parts.append(
                    f"<div class='col'><span class='label'>built · {html.escape(Path(rel).name)}</span>"
                    f"<img src='{copy(root / rel)}'></div>",
                )
            if not row.baselines:
                parts.append(f"<p class='none'>{html.escape(row.implementation or '')}</p>")
            parts.append("</div></section>")
    parts.append("</body></html>")
    index = out / "index.html"
    index.write_text("\n".join(parts), encoding="utf-8")
    return index


def main(argv: list[str] | None = None, root: Path = ROOT) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--base")
    parser.add_argument("--require", action="append", default=[])
    parser.add_argument("--html", type=Path)
    args = parser.parse_args(argv)

    specs = [parse_spec(p) for p in sorted((root / SPECS).glob("*.md")) if p.name != "README.md"]
    required = set(args.require)
    if args.base:
        required |= changed_specs(root, args.base)
    problems = check(root, specs, required)
    if args.html:
        index = write_html(root, specs, args.html if args.html.is_absolute() else root / args.html)
        print(f"compare page: {index}")
    for problem in problems:
        print(problem)
    if problems:
        print(f"{len(problems)} problem(s)", file=sys.stderr)
        return 1
    mapped = sum(1 for s in specs if s.has_mapping)
    print(f"ok: {len(specs)} specs, every design image committed, {mapped} mapped to baselines")
    return 0


if __name__ == "__main__":
    sys.exit(main())
