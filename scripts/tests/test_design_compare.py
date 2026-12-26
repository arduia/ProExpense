"""Tests for scripts/design-compare.py (AGENTS.md Step 2.1 / Step 6, design-to-implementation check).

Run: python3 -m unittest discover -s scripts/tests -v
"""

import importlib.util
import io
import sys
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent.parent / "design-compare.py"
spec = importlib.util.spec_from_file_location("design_compare", SCRIPT)
dc = importlib.util.module_from_spec(spec)
sys.modules["design_compare"] = dc
spec.loader.exec_module(dc)

PNG = b"\x89PNG\r\n\x1a\n"


def repo(files):
    root = Path(tempfile.mkdtemp())
    for name, content in files.items():
        path = root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(content) if isinstance(content, bytes) else path.write_text(content, encoding="utf-8")
    return root


def spec_md(rows, mapping=True):
    head = "| State | Light | Dark |" + (" Implementation |" if mapping else "")
    sep = "|---|---|---|" + ("---|" if mapping else "")
    return "# 30 · Thing\n\n## States\n\n" + "\n".join([head, sep, *rows]) + "\n\n## Behavior\n\n- x\n"


ROW = (
    "| Detail | ![](../screenshots/screens/thing-light.png) | ![](../screenshots/screens/thing-dark.png) "
    "| `ThingScreenshotTest.detail` |"
)
IMAGES = {
    "design-system-spec/screenshots/screens/thing-light.png": PNG,
    "design-system-spec/screenshots/screens/thing-dark.png": PNG,
}
BASELINE = {"app/src/test/screenshots/com.arduia.expense.ui.thing.ThingScreenshotTest.detail.png": PNG}


def run(root, *args):
    out = io.StringIO()
    with redirect_stdout(out):
        code = dc.main(["--check", *args], root=root)
    return code, out.getvalue()


class CheckTest(unittest.TestCase):
    def test_committed_mockups_and_existing_baselines_pass(self):
        root = repo({"design-system-spec/screens/30-thing.md": spec_md([ROW]), **IMAGES, **BASELINE})
        code, out = run(root, "--require", "30-thing.md")
        self.assertEqual(code, 0, out)

    def test_a_mockup_the_spec_points_at_but_never_committed_fails(self):
        root = repo({"design-system-spec/screens/30-thing.md": spec_md([ROW]), **BASELINE})
        code, out = run(root)
        self.assertEqual(code, 1)
        self.assertIn("thing-light.png is not committed", out)

    def test_a_named_baseline_that_does_not_exist_fails(self):
        root = repo({"design-system-spec/screens/30-thing.md": spec_md([ROW]), **IMAGES})
        code, out = run(root)
        self.assertEqual(code, 1)
        self.assertIn("ThingScreenshotTest.detail, which has no baseline", out)

    def test_no_baseline_needs_a_reason(self):
        bare = "| Detail | — no mockup | — no mockup | — |"
        reasoned = "| Detail | — no mockup | — no mockup | — covered by a unit test only |"
        code, out = run(repo({"design-system-spec/screens/30-thing.md": spec_md([bare])}))
        self.assertEqual(code, 1)
        self.assertIn("gives no reason", out)
        code, out = run(repo({"design-system-spec/screens/30-thing.md": spec_md([reasoned])}))
        self.assertEqual(code, 0, out)

    def test_a_required_spec_without_the_implementation_column_fails(self):
        plain = "| Detail | ![](../screenshots/screens/thing-light.png) | ![](../screenshots/screens/thing-dark.png) |"
        root = repo({"design-system-spec/screens/30-thing.md": spec_md([plain], mapping=False), **IMAGES})
        self.assertEqual(run(root)[0], 0)
        code, out = run(root, "--require", "30-thing.md")
        self.assertEqual(code, 1)
        self.assertIn("no Implementation column", out)

    def test_a_second_table_without_the_column_does_not_unmap_the_first(self):
        text = spec_md([ROW]).replace("## Behavior", "### More states\n\n| Other | Light |\n|---|---|\n| Old | - |\n\n## Behavior")
        root = repo({"design-system-spec/screens/30-thing.md": text, **IMAGES, **BASELINE})
        code, out = run(root, "--require", "30-thing.md")
        self.assertEqual(code, 0, out)

    def test_a_missing_baseline_in_a_second_table_is_found(self):
        head = "| State | Requirement | Light | Dark | Implementation |\n|---|---|---|---|---|\n"
        row = ROW.replace("| Detail |", "| Detail | R1 |").replace(".detail`", ".gone`")
        text = spec_md([ROW]).replace("## Behavior", f"### More states\n\n{head}{row}\n\n## Behavior")
        root = repo({"design-system-spec/screens/30-thing.md": text, **IMAGES, **BASELINE})
        code, out = run(root)
        self.assertEqual(code, 1)
        self.assertIn("ThingScreenshotTest.gone", out)

    def test_the_compare_page_puts_each_mockup_beside_its_baseline(self):
        root = repo({"design-system-spec/screens/30-thing.md": spec_md([ROW]), **IMAGES, **BASELINE})
        page = root / "build" / "compare"
        code, _ = run(root, "--html", str(page))
        self.assertEqual(code, 0)
        html = (page / "index.html").read_text(encoding="utf-8")
        self.assertIn("design · thing-light.png", html)
        self.assertIn("built · com.arduia.expense.ui.thing.ThingScreenshotTest.detail.png", html)
        self.assertTrue((page / "img" / "thing-dark.png").is_file())


if __name__ == "__main__":
    unittest.main()
