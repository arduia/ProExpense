"""Tests for scripts/pr-review-sheet.py (AGENTS.md Step 7.2).

Run: python3 -m unittest discover -s scripts/tests -v
"""

import importlib.util
import json
import re
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent.parent / "pr-review-sheet.py"
spec = importlib.util.spec_from_file_location("pr_review_sheet", SCRIPT)
prs = importlib.util.module_from_spec(spec)
spec.loader.exec_module(prs)

try:
    import openpyxl  # noqa: F401

    HAS_OPENPYXL = True
except ImportError:
    HAS_OPENPYXL = False

FILES = [
    ("Modified", "AGENTS.md", None, 10, 2),
    ("Added", "app/src/main/A.kt", None, 40, 0),
    ("Renamed", "feature/history/src/B.kt", "feature/history/src/Old.kt", 3, 3),
    ("Added", "app/src/test/screenshots/one.png", None, "binary", "binary"),
    ("Added", "app/src/test/screenshots/two.png", None, "binary", "binary"),
]


def entry(**overrides):
    base = {"summary": "Short description.", "changes": ["One change."], "verdict": "ok", "judgment": ["Fine."]}
    base.update(overrides)
    return base


def notes(**file_overrides):
    files = {
        "AGENTS.md": entry(),
        "app/src/main/A.kt": entry(),
        "feature/history/src/B.kt": entry(),
        "app/src/test/screenshots/*.png": entry(),
    }
    files.update(file_overrides)
    return {"title": "T", "summary": "S", "files": files}


class NumstatPathTest(unittest.TestCase):
    def test_plain_path_is_unchanged(self):
        self.assertEqual(prs.numstat_path("app/A.kt"), "app/A.kt")

    def test_braced_rename_keeps_new_path(self):
        self.assertEqual(prs.numstat_path("app/{old => new}/A.kt"), "app/new/A.kt")

    def test_rename_into_and_out_of_empty_segment(self):
        self.assertEqual(prs.numstat_path("a/b/{ => c}/D.kt"), "a/b/c/D.kt")
        self.assertEqual(prs.numstat_path("a/{b => }/D.kt"), "a/D.kt")

    def test_whole_path_rename(self):
        self.assertEqual(prs.numstat_path("old.md => new.md"), "new.md")


class ValidateNotesTest(unittest.TestCase):
    def test_complete_notes_pass_and_globs_cover_groups(self):
        mapping, problems = prs.validate_notes(notes(), FILES)
        self.assertEqual(problems, [])
        self.assertEqual(len(mapping), len(FILES))

    def test_exact_path_wins_over_glob(self):
        exact = entry(summary="Exact.")
        mapping, problems = prs.validate_notes(notes(**{"app/src/test/screenshots/one.png": exact}), FILES)
        self.assertEqual(problems, [])
        self.assertEqual(mapping["app/src/test/screenshots/one.png"]["summary"], "Exact.")

    def test_missing_file_fails(self):
        n = notes()
        del n["files"]["AGENTS.md"]
        _, problems = prs.validate_notes(n, FILES)
        self.assertTrue(any("no summary" in p and "AGENTS.md" in p for p in problems))

    def test_stale_key_fails(self):
        _, problems = prs.validate_notes(notes(**{"gone/File.kt": entry()}), FILES)
        self.assertTrue(any("match no changed file" in p for p in problems))

    def test_summary_must_be_one_short_line(self):
        _, long_problems = prs.validate_notes(notes(**{"AGENTS.md": entry(summary="x" * 141)}), FILES)
        _, multi_problems = prs.validate_notes(notes(**{"AGENTS.md": entry(summary="a\nb")}), FILES)
        self.assertTrue(any("one short line" in p for p in long_problems))
        self.assertTrue(any("one short line" in p for p in multi_problems))

    def test_changes_and_judgment_need_points(self):
        for field in ("changes", "judgment"):
            for bad in ([], [""], "text", None):
                with self.subTest(field=field, bad=bad):
                    _, problems = prs.validate_notes(notes(**{"AGENTS.md": entry(**{field: bad})}), FILES)
                    self.assertTrue(any(f"'{field}' for AGENTS.md" in p for p in problems))

    def test_verdict_must_be_known(self):
        _, problems = prs.validate_notes(notes(**{"AGENTS.md": entry(verdict="meh")}), FILES)
        self.assertTrue(any("'verdict' for AGENTS.md" in p for p in problems))

    def test_critical_needs_review_focus(self):
        _, problems = prs.validate_notes(notes(**{"AGENTS.md": entry(critical=True)}), FILES)
        self.assertTrue(any("critical file without a review focus" in p for p in problems))

    def test_impact_is_optional_but_must_be_points(self):
        _, ok = prs.validate_notes(notes(**{"AGENTS.md": entry(impact=["Affects every agent."])}), FILES)
        _, bad = prs.validate_notes(notes(**{"AGENTS.md": entry(impact=[""])}), FILES)
        top = notes()
        top["impact"] = "text"
        _, bad_top = prs.validate_notes(top, FILES)
        self.assertEqual(ok, [])
        self.assertTrue(any("'impact' for AGENTS.md" in p for p in bad))
        self.assertTrue(any("top-level 'impact'" in p for p in bad_top))

    def test_missing_top_level_fields_fail(self):
        _, problems = prs.validate_notes({"title": "", "summary": "S", "files": {}}, FILES)
        self.assertTrue(any("'title'" in p for p in problems))


class LightReviewTest(unittest.TestCase):
    """Docs and comment-only changes need a summary but no detailed review."""

    def _docs_only(self, path, **extra):
        e = {"summary": "Short description.", "changes": ["One change."]}
        e.update(extra)
        return notes(**{path: e})

    def test_docs_file_without_verdict_passes_and_is_marked_not_reviewed(self):
        mapping, problems = prs.validate_notes(self._docs_only("AGENTS.md"), FILES)
        self.assertEqual(problems, [])
        self.assertEqual(prs.effective_verdict("AGENTS.md", mapping["AGENTS.md"]), prs.SKIPPED)

    def test_code_file_without_verdict_still_fails(self):
        _, problems = prs.validate_notes(self._docs_only("app/src/main/A.kt"), FILES)
        self.assertTrue(any("'verdict' for app/src/main/A.kt" in p for p in problems))

    def test_comment_only_code_change_can_be_marked_light(self):
        _, problems = prs.validate_notes(self._docs_only("app/src/main/A.kt", light=True), FILES)
        self.assertEqual(problems, [])

    def test_docs_file_may_still_carry_a_review(self):
        mapping, problems = prs.validate_notes(notes(**{"AGENTS.md": entry(verdict="concern")}), FILES)
        self.assertEqual(problems, [])
        self.assertEqual(prs.effective_verdict("AGENTS.md", mapping["AGENTS.md"]), "concern")

    def test_a_half_filled_review_on_docs_is_still_checked(self):
        _, problems = prs.validate_notes(self._docs_only("AGENTS.md", verdict="ok"), FILES)
        self.assertTrue(any("'judgment' for AGENTS.md" in p for p in problems))

    def test_not_reviewed_rows_sort_after_reviewed_ones_and_are_counted(self):
        mapping, _ = prs.validate_notes(self._docs_only("AGENTS.md"), FILES)
        rows = prs.review_rows(FILES, mapping)
        self.assertEqual(rows[-1]["path"], "AGENTS.md")
        self.assertIn("not reviewed (docs/comments) 1", prs.verdict_counts(rows))


class ResolvedTest(unittest.TestCase):
    """Concerns the agent fixed itself (AGENTS.md Step 7.2, auto-resolve)."""

    def test_resolved_is_optional_but_must_be_points(self):
        _, ok = prs.validate_notes(notes(**{"AGENTS.md": entry(resolved=["Fixed X by Y."])}), FILES)
        _, bad = prs.validate_notes(notes(**{"AGENTS.md": entry(resolved=[""])}), FILES)
        self.assertEqual(ok, [])
        self.assertTrue(any("'resolved' for AGENTS.md" in p for p in bad))

    def test_resolved_points_show_in_the_judgment_cell(self):
        cell = prs.judgment_cell(entry(resolved=["Fixed X by Y."]), "ok")
        self.assertIn("Resolved by agent:", cell)
        self.assertIn("Fixed X by Y.", cell)

    def test_page_carries_resolved_points_for_its_section(self):
        mapping = {"a.kt": entry(resolved=["Fixed X by Y."])}
        with tempfile.TemporaryDirectory() as tmp:
            xlsx = Path(tmp) / "r.xlsx"
            xlsx.write_bytes(b"x")
            page = Path(tmp) / "index.html"
            prs.write_page(PageTest()._meta(), [("Added", "a.kt", None, 1, 0)], mapping, page, xlsx)
            html = page.read_text(encoding="utf-8")
        data = json.loads(re.search(r'<script id="review-data" type="application/json">(.*?)</script>', html, re.S).group(1))
        self.assertEqual(data["files"][0]["resolved"], ["Fixed X by Y."])
        self.assertIn(["Resolved by agent", "1"], data["meta"]["facts"])
        self.assertIn('id="resolved-section"', html)

    @unittest.skipUnless(HAS_OPENPYXL, "openpyxl not installed")
    def test_workbook_summary_lists_resolved_points(self):
        from openpyxl import load_workbook

        mapping, _ = prs.validate_notes(notes(**{"AGENTS.md": entry(resolved=["Fixed X by Y."])}), FILES)
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "r.xlsx"
            prs.build_workbook(PageTest()._meta(), FILES, mapping, out)
            summary = load_workbook(out)["Summary"]
        values = [c.value for row in summary.iter_rows() for c in row if c.value]
        self.assertIn("Resolved by agent", values)
        self.assertTrue(any(isinstance(v, str) and "AGENTS.md" in v and "Fixed X by Y." in v for v in values))

    def test_resolved_alone_does_not_count_as_an_open_concern(self):
        mapping, _ = prs.validate_notes(notes(**{"AGENTS.md": entry(resolved=["Fixed."])}), FILES)
        rows = prs.review_rows(FILES, mapping)
        self.assertNotIn("AGENTS.md", [r["path"] for r in rows if r["verdict"] in prs.RAISED])


class ReviewRowsTest(unittest.TestCase):
    def test_order_is_blocker_then_critical_then_concern_then_rest(self):
        mapping, _ = prs.validate_notes(
            notes(
                **{
                    "AGENTS.md": entry(verdict="concern"),
                    "app/src/main/A.kt": entry(critical=True, review="Check it."),
                    "feature/history/src/B.kt": entry(verdict="blocker"),
                }
            ),
            FILES,
        )
        order = [r["path"] for r in prs.review_rows(FILES, mapping)]
        self.assertEqual(order[:3], ["feature/history/src/B.kt", "app/src/main/A.kt", "AGENTS.md"])


class ArtifactTitleTest(unittest.TestCase):
    def test_before_and_after_the_pr_exists(self):
        self.assertEqual(prs.artifact_title("feature/x"), "PR review — feature/x (no PR yet)")
        self.assertEqual(
            prs.artifact_title("feature/x", "https://github.com/o/r/pull/42"), "PR review — #42 feature/x"
        )


class PageTest(unittest.TestCase):
    def _meta(self):
        return {
            "title": "T",
            "summary": "S",
            "impact": [],
            "branch": "b",
            "base": "origin/x",
            "head": "abc",
            "pr": None,
            "generated": "now",
        }

    def test_markup_in_notes_cannot_break_out_of_the_data_block(self):
        hostile = entry(summary="</script><img src=x onerror=alert(1)>")
        files = [("Added", "a/</script>.kt", None, 1, 0)]
        mapping = {"a/</script>.kt": hostile}
        with tempfile.TemporaryDirectory() as tmp:
            xlsx = Path(tmp) / "r.xlsx"
            xlsx.write_bytes(b"PK-not-a-real-workbook")
            page = Path(tmp) / "index.html"
            prs.write_page(self._meta(), files, mapping, page, xlsx)
            html = page.read_text(encoding="utf-8")
        data = re.search(r'<script id="review-data" type="application/json">(.*?)</script>', html, re.S)
        self.assertIsNotNone(data)
        self.assertNotIn("<", data.group(1))
        parsed = json.loads(data.group(1))
        self.assertEqual(parsed["files"][0]["summary"], hostile["summary"])


@unittest.skipUnless(HAS_OPENPYXL, "openpyxl not installed")
class WorkbookTest(unittest.TestCase):
    def test_columns_and_highlighting(self):
        from openpyxl import load_workbook

        mapping, _ = prs.validate_notes(
            notes(**{"AGENTS.md": entry(critical=True, review="Check it.", verdict="concern")}), FILES
        )
        meta = PageTest()._meta()
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "r.xlsx"
            prs.build_workbook(meta, FILES, mapping, out)
            wb = load_workbook(out)
        self.assertEqual(wb.sheetnames, ["Summary", "Files"])
        files = wb["Files"]
        headers = [c.value for c in files[1]]
        self.assertEqual(headers[:5], ["#", "Path", "Summary of change", "Reviewer judgment", "Review focus"])
        self.assertNotIn("Critical", headers)
        self.assertEqual(files["B2"].value, "AGENTS.md")
        self.assertEqual(files["B2"].fill.fgColor.rgb[-6:], prs.RED_FILL)
        self.assertEqual(files["D2"].fill.fgColor.rgb[-6:], prs.AMBER_FILL)
        self.assertEqual(files.max_row - 1, len(FILES))


if __name__ == "__main__":
    unittest.main()
