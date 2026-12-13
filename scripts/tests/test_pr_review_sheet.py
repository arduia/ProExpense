"""Tests for scripts/pr-review-sheet.py (AGENTS.md Step 7.2).

Run: python3 -m unittest discover -s scripts/tests -v
"""

import copy
import importlib.util
import json
import re
import subprocess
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


def checklist(**overrides):
    base = {key: {"status": "untouched"} for key in prs.SECURITY_CHECKS}
    base.update(overrides)
    return base


def scenario(**overrides):
    base = {
        "id": "US-LOG-2 / Scenario 1",
        "scenario": "Saving a valid expense",
        "summary": "The record is stored with the typed amount.",
        "tests": ["QuickLogViewModelTest.savesValidAmount"],
        "status": "pass",
    }
    base.update(overrides)
    return base


def notes(files=None, **top):
    base_files = {
        "AGENTS.md": {},
        "app/src/main/A.kt": {},
        "feature/history/src/B.kt": {},
        "app/src/test/screenshots/*.png": {},
    }
    base_files.update(files or {})
    base = {
        "title": "T",
        "summary": "S",
        "security": checklist(),
        "tests": {"scenarios": [scenario()]},
        "files": base_files,
        "screens": {"app/src/test/screenshots/*.png": {"description": "Recorded baselines."}},
    }
    base.update(top)
    return base


def problems_of(n):
    return prs.validate_notes(n, FILES)[1]


def assert_problem(test, n, pattern):
    problems = problems_of(n)
    test.assertTrue(any(re.search(pattern, p) for p in problems), f"no problem matching {pattern!r} in {problems}")


class NumstatPathTest(unittest.TestCase):
    def test_plain_path_is_unchanged(self):
        self.assertEqual(prs.numstat_path("app/A.kt"), "app/A.kt")

    def test_braced_rename_keeps_new_path(self):
        self.assertEqual(prs.numstat_path("app/{old => new}/A.kt"), "app/new/A.kt")

    def test_rename_into_and_out_of_empty_segment(self):
        self.assertEqual(prs.numstat_path("a/b/{ => c}/D.kt"), "a/b/c/D.kt")
        self.assertEqual(prs.numstat_path("a/{b => }/D.kt"), "a/D.kt")

    def test_whole_path_rename(self):
        self.assertEqual(prs.numstat_path("old/A.kt => new/A.kt"), "new/A.kt")


class CoverageTest(unittest.TestCase):
    def test_complete_notes_pass_and_globs_cover_groups(self):
        mapping, problems = prs.validate_notes(notes(), FILES)
        self.assertEqual(problems, [])
        self.assertEqual(len(mapping), len(FILES))

    def test_empty_entry_means_nothing_to_raise(self):
        mapping, _ = prs.validate_notes(notes(), FILES)
        self.assertEqual(mapping["app/src/main/A.kt"], {})

    def test_exact_path_wins_over_glob(self):
        n = notes({"app/src/test/screenshots/one.png": {"concerns": ["Exact."]}})
        mapping, problems = prs.validate_notes(n, FILES)
        self.assertEqual(problems, [])
        self.assertEqual(mapping["app/src/test/screenshots/one.png"]["concerns"], ["Exact."])

    def test_overview_is_optional_and_validated(self):
        self.assertEqual(problems_of(notes()), [])
        self.assertEqual(problems_of(notes(overview={"key_points": ["a"], "not_included": "b", "checked": "c", "risks": ["d"]})), [])
        assert_problem(self, notes(overview={"key_points": []}), "key_points")
        assert_problem(self, notes(overview={"bogus": "x"}), "unknown field")
        assert_problem(self, notes(overview="text"), "'overview' must be an object")

    def test_overview_data_is_plain_language_model(self):
        n = notes(overview={"key_points": ["Kp"], "not_included": "Ni", "checked": "Ch"})
        mapping, _ = prs.validate_notes(n, FILES)
        data = prs.overview_data(meta(), n, FILES, mapping)
        self.assertEqual(data["keyPoints"], ["Kp"])
        self.assertEqual(data["notIncluded"], "Ni")
        self.assertEqual(data["securityTouched"], [])
        self.assertIn("test scenarios pass", data["checks"])
        self.assertFalse(any(m["name"] == "(root)" and m["files"] == 0 for m in data["modules"]))

    def test_missing_file_fails(self):
        n = notes()
        del n["files"]["app/src/main/A.kt"]
        assert_problem(self, n, r"changed files with no notes entry:[\s\S]*app/src/main/A.kt")

    def test_stale_key_fails(self):
        assert_problem(self, notes({"gone.kt": {}}), r"match no changed file[\s\S]*gone.kt")

    def test_missing_top_level_fields_fail(self):
        for key in ("title", "summary", "files", "security", "tests"):
            n = notes()
            del n[key]
            assert_problem(self, n, f"'{key}'")

    def test_v1_fields_are_rejected_with_a_hint(self):
        n = notes({"app/src/main/A.kt": {"summary": "x", "verdict": "ok"}})
        assert_problem(self, n, r"app/src/main/A.kt.*unknown field.*summary")


class FileEntryTest(unittest.TestCase):
    def test_lists_must_hold_non_empty_points(self):
        for field in ("concerns", "resolved", "impact"):
            assert_problem(self, notes({"app/src/main/A.kt": {field: []}}), f"'{field}'")
            assert_problem(self, notes({"app/src/main/A.kt": {field: [" "]}}), f"'{field}'")

    def test_security_points_need_a_known_severity(self):
        bad = {"app/src/main/A.kt": {"security": [{"severity": "huge", "point": "x"}]}}
        assert_problem(self, notes(bad), r"security.*severity")
        no_point = {"app/src/main/A.kt": {"security": [{"severity": "high", "point": ""}]}}
        assert_problem(self, notes(no_point), r"security")

    def test_blocker_needs_concerns(self):
        assert_problem(self, notes({"app/src/main/A.kt": {"blocker": True}}), r"blocker.*concerns")

    def test_critical_needs_review_focus(self):
        assert_problem(self, notes({"app/src/main/A.kt": {"critical": True}}), r"critical file without a review focus")


class SecurityChecklistTest(unittest.TestCase):
    def test_every_check_must_be_answered(self):
        n = notes()
        del n["security"]["network"]
        assert_problem(self, n, r"security checklist is missing: network")

    def test_unknown_check_fails(self):
        n = notes(security=checklist(vibes={"status": "ok", "note": "x"}))
        assert_problem(self, n, r"unknown security check: vibes")

    def test_status_must_be_known(self):
        assert_problem(self, notes(security=checklist(network={"status": "fine"})), r"network.*status")

    def test_touched_checks_need_a_note(self):
        for status in ("ok", "risk"):
            assert_problem(self, notes(security=checklist(storage={"status": status})), r"storage.*note")

    def test_untouched_needs_no_note(self):
        self.assertEqual(problems_of(notes()), [])


class TestScenariosTest(unittest.TestCase):
    def test_scenarios_or_a_reason_is_required(self):
        assert_problem(self, notes(tests={}), r"'tests'")
        self.assertEqual(problems_of(notes(tests={"none": "Docs-only PR."})), [])

    def test_scenarios_and_none_are_exclusive(self):
        assert_problem(self, notes(tests={"none": "x", "scenarios": [scenario()]}), r"either")

    def test_scenario_fields_are_required(self):
        for field in ("id", "scenario"):
            assert_problem(self, notes(tests={"scenarios": [scenario(**{field: ""})]}), f"scenario 1.*'{field}'")

    def test_status_must_be_known(self):
        assert_problem(self, notes(tests={"scenarios": [scenario(status="green")]}), r"scenario 1.*status")

    def test_tests_required_unless_gap(self):
        assert_problem(self, notes(tests={"scenarios": [scenario(tests=[])]}), r"scenario 1.*'tests'")
        self.assertEqual(problems_of(notes(tests={"scenarios": [scenario(status="gap", tests=[])]})), [])

    def test_attention_first_order(self):
        scenarios = [
            scenario(id="a", status="pass"),
            scenario(id="b", status="not-run"),
            scenario(id="c", status="gap", tests=[]),
            scenario(id="d", status="fail"),
        ]
        self.assertEqual([s["id"] for s in prs.scenario_rows(scenarios)], ["d", "c", "b", "a"])

    def test_counts(self):
        scenarios = [scenario(status="pass"), scenario(status="pass"), scenario(status="fail")]
        self.assertEqual(prs.scenario_counts({"scenarios": scenarios}), "3 — 2 pass, 1 fail")
        self.assertEqual(prs.scenario_counts({"none": "Docs only."}), "none — Docs only.")


class RequirementTraceabilityTest(unittest.TestCase):
    def reqs(self, **tests):
        return prs.requirement_rows(tests)

    def test_requirement_comes_from_the_id_prefix_or_the_explicit_field(self):
        self.assertEqual(prs.requirement_of(scenario(id="US-LOG-2 / Scenario 3")), "US-LOG-2")
        self.assertEqual(prs.requirement_of(scenario(id="REQ-HOME-2", requirement="US-HOME-1")), "US-HOME-1")

    def test_scenarios_group_under_their_requirement_with_unique_tests(self):
        rows = self.reqs(scenarios=[
            scenario(id="US-A-1 / S1", tests=["T.one", "T.two"]),
            scenario(id="US-A-1 / S2", tests=["T.two"]),
        ])
        self.assertEqual(len(rows), 1)
        self.assertEqual(rows[0]["tests"], ["T.one", "T.two"])
        self.assertEqual(rows[0]["coverage"], "covered")

    def test_coverage_verdicts(self):
        rows = {r["id"]: r["coverage"] for r in self.reqs(scenarios=[
            scenario(id="F / 1", status="fail"), scenario(id="F / 2"),
            scenario(id="U / 1", status="gap", tests=[]),
            scenario(id="P / 1"), scenario(id="P / 2", status="not-run"),
            scenario(id="C / 1"),
        ])}
        self.assertEqual(rows, {"F": "failing", "U": "uncovered", "P": "partial", "C": "covered"})

    def test_attention_first_and_declared_requirement_without_scenario_is_uncovered(self):
        rows = self.reqs(
            requirements=[{"id": "US-X-9", "title": "Never tested"}, {"id": "C", "title": "Fine"}],
            scenarios=[scenario(id="C / 1")],
        )
        self.assertEqual([(r["id"], r["coverage"]) for r in rows], [("US-X-9", "uncovered"), ("C", "covered")])

    def test_declared_requirements_are_validated(self):
        good = {"requirements": [{"id": "US-A-1", "title": "A"}], "scenarios": [scenario(id="US-A-1 / S1")]}
        self.assertEqual(problems_of(notes(tests=good)), [])
        assert_problem(self, notes(tests={**good, "requirements": [{"id": "US-A-1"}]}), r"requirement 1.*'title'")
        assert_problem(self, notes(tests={**good, "requirements": [{"id": "US-A-1", "title": "A"}, {"id": "US-A-1", "title": "B"}]}), r"declared twice")
        assert_problem(self, notes(tests={**good, "scenarios": [scenario(id="US-Z-1 / S1")]}), r"US-Z-1.*does not declare")
        assert_problem(self, notes(tests={"none": "Docs.", "requirements": [{"id": "A", "title": "A"}]}), r"either|requirements")

    def test_change_kind_defaults_to_updated_and_totals_feed_the_pie(self):
        rows = self.reqs(requirements=[{"id": "A", "title": "A", "change": "added"}, {"id": "B", "title": "B"}],
                         scenarios=[scenario(id="A / 1"), scenario(id="B / 1")])
        self.assertEqual({r["id"]: r["change"] for r in rows}, {"A": "Added", "B": "Updated"})
        assert_problem(self, notes(tests={"requirements": [{"id": "A", "title": "A", "change": "new"}], "scenarios": [scenario(id="A / 1")]}), r"'change'")

    def test_mapping_is_flat_per_scenario(self):
        rows = self.reqs(requirements=[{"id": "A", "title": "A"}, {"id": "B", "title": "B"}],
                         scenarios=[scenario(id="A / 1"), scenario(id="A / 2")])
        flat = [(r["id"], sc["id"] if sc else None, first, span) for _, r, sc, first, span in prs.mapping_rows(rows)]
        self.assertEqual(flat, [("B", None, True, 1), ("A", "A / 1", True, 2), ("A", "A / 2", False, 2)])

    def test_verifies_summary_replaces_test_names_in_the_requirement_view(self):
        self.assertEqual(prs.related_tests(scenario(verifies=" Rejects amounts above the limit. ", tests=["T.a", "T.b"])), ["Rejects amounts above the limit."])
        self.assertEqual(prs.related_tests(scenario(tests=["T.a"])), ["T.a"])
        assert_problem(self, notes(tests={"scenarios": [scenario(verifies="a\nb")]}), r"'verifies'")
        assert_problem(self, notes(tests={"scenarios": [scenario(verifies="x" * 201)]}), r"'verifies'")

    def test_scenario_summary_is_optional(self):
        s = scenario(); s.pop("summary", None)
        self.assertEqual(problems_of(notes(tests={"scenarios": [s]})), [])

    def test_notes_without_requirements_still_validate(self):
        self.assertEqual(problems_of(notes()), [])


class OrderingTest(unittest.TestCase):
    def test_order_is_blocker_then_high_security_then_critical_then_raised_then_rest(self):
        files = [
            ("Added", "a.kt", None, 1, 0),
            ("Added", "b.kt", None, 1, 0),
            ("Added", "c.kt", None, 1, 0),
            ("Added", "d.kt", None, 1, 0),
            ("Added", "e.kt", None, 1, 0),
        ]
        mapping = {
            "a.kt": {},
            "b.kt": {"concerns": ["x"]},
            "c.kt": {"critical": True, "review": "r"},
            "d.kt": {"security": [{"severity": "high", "point": "p"}]},
            "e.kt": {"concerns": ["x"], "blocker": True},
        }
        self.assertEqual([r["path"] for r in prs.review_rows(files, mapping)], ["e.kt", "d.kt", "c.kt", "b.kt", "a.kt"])

    def test_highlights_merge_checklist_risks_and_file_points_by_severity(self):
        security = checklist(storage={"status": "risk", "note": "Migration drops a column."})
        mapping = {
            "a.kt": {"security": [{"severity": "low", "point": "Low one."}]},
            "b.kt": {"security": [{"severity": "high", "point": "High one."}]},
        }
        highlights = prs.security_highlights(security, mapping)
        self.assertEqual([h["severity"] for h in highlights], ["high", "medium", "low"])
        self.assertEqual(highlights[1]["where"], prs.SECURITY_CHECKS["storage"])

    def test_resolved_alone_is_not_an_open_concern(self):
        mapping = {"a.kt": {"resolved": ["Fixed."]}}
        self.assertEqual(prs.open_concern_count(mapping), 0)


SHOT = "app/src/test/screenshots/com.arduia.expense.ui.home.HomeScreenshotTest.home_empty_dark.png"
SHOT_FILES = FILES[:3] + [
    ("Added", "shared/src/test/screenshots/com.arduia.expense.ui.design.ChipScreenshotTest.chip_row.png", None, "binary", "binary"),
    ("Deleted", "app/src/test/screenshots/com.arduia.expense.ui.home.HomeScreenshotTest.home_old.png", None, "binary", "binary"),
]


def shot_notes(screens):
    return notes({"shared/src/test/screenshots/*.png": {}}, screens=screens)


class ChangedScreensTest(unittest.TestCase):
    def test_screenshot_paths_are_recognised_and_named(self):
        self.assertTrue(prs.is_screenshot(SHOT))
        self.assertFalse(prs.is_screenshot("app/src/main/res/drawable/icon.png"))
        self.assertEqual(prs.screen_parts(SHOT), ("Home", "home_empty_dark"))
        self.assertEqual(prs.screen_parts("x/src/test/screenshots/odd.png"), ("odd", "odd"))

    def test_every_changed_screenshot_needs_a_screens_entry(self):
        good = {"*HomeScreenshotTest*": {"description": "Home empty state now shows the budget invite."},
                "*ChipScreenshotTest*": {"description": "New compact chip row."}}
        self.assertEqual(prs.validate_notes(shot_notes(good), SHOT_FILES)[1], [])
        problems = prs.validate_notes(shot_notes({"*HomeScreenshotTest*": good["*HomeScreenshotTest*"]}), SHOT_FILES)[1]
        self.assertTrue(any("changed screenshots with no 'screens' entry" in p and "ChipScreenshotTest" in p for p in problems))

    def test_screens_entries_need_a_short_description_and_must_match(self):
        bad = {"*HomeScreenshotTest*": {"description": ""}, "*ChipScreenshotTest*": {"description": "x" * 200},
               "*GoneScreenshotTest*": {"description": "stale"}}
        problems = prs.validate_notes(shot_notes(bad), SHOT_FILES)[1]
        self.assertTrue(any("*HomeScreenshotTest*" in p and "description" in p for p in problems))
        self.assertTrue(any("*ChipScreenshotTest*" in p and "description" in p for p in problems))
        self.assertTrue(any("match no changed screenshot" in p and "GoneScreenshotTest" in p for p in problems))

    def test_no_screenshots_means_no_screens_section_needed(self):
        n = notes()
        del n["screens"]
        del n["files"]["app/src/test/screenshots/*.png"]
        self.assertEqual(prs.validate_notes(n, FILES[:3])[1], [])

    def test_screen_rows_group_by_screen_with_change_kind(self):
        screens = {"*HomeScreenshotTest*": {"description": "Home."}, "*ChipScreenshotTest*": {"screen": "Chip row", "description": "Chip."}}
        rows = prs.screen_rows(SHOT_FILES, screens)
        self.assertEqual([(r["screen"], r["state"], r["change"]) for r in rows],
                         [("Chip row", "chip_row", "Created"), ("Home", "home_old", "Removed")])
        self.assertEqual(prs.screen_counts(rows), "2 — 1 created, 1 removed")

    def test_images_come_from_the_merge_base_and_head_with_unique_names(self):
        repo = Path(tempfile.mkdtemp())
        run = lambda *a: subprocess.run(["git", "-C", str(repo), *a], check=True, capture_output=True)  # noqa: E731
        run("init", "-q", "-b", "base")
        run("config", "user.email", "t@example.com")
        run("config", "user.name", "t")
        shot = lambda module, body: ((repo / module / "src/test/screenshots/X.s.png").parent.mkdir(parents=True, exist_ok=True),  # noqa: E731
                                     (repo / module / "src/test/screenshots/X.s.png").write_bytes(body))
        shot("app", b"app-v1")
        shot("shared", b"shared-v1")
        run("add", "-A")
        run("commit", "-qm", "base")
        run("checkout", "-qb", "pr")
        shot("app", b"app-v2")
        (repo / "shared/src/test/screenshots/X.s.png").unlink()
        run("add", "-A")
        run("commit", "-qm", "pr")
        run("checkout", "-q", "base")
        shot("app", b"app-later-on-base")  # base moves on; the PR's "before" must stay at the merge base
        run("commit", "-qam", "later")
        rows = prs.screen_rows([("Modified", "app/src/test/screenshots/X.s.png", None, "binary", "binary"),
                                ("Deleted", "shared/src/test/screenshots/X.s.png", None, "binary", "binary")],
                               {"*/src/test/screenshots/*.png": {"description": "d"}})
        out = Path(tempfile.mkdtemp())
        old_root = prs.ROOT
        prs.ROOT = repo
        try:
            served = prs.write_screen_images("base", "pr", rows, out)
        finally:
            prs.ROOT = old_root
        self.assertEqual(sorted(served), ["screens/after/app-X.s.png", "screens/before/app-X.s.png",
                                          "screens/before/shared-X.s.png"])
        self.assertEqual((out / "screens/before/app-X.s.png").read_bytes(), b"app-v1")
        self.assertEqual((out / "screens/after/app-X.s.png").read_bytes(), b"app-v2")
        removed = next(r for r in rows if r["change"] == "Removed")
        self.assertIsNone(removed["after"])


class ArtifactTitleTest(unittest.TestCase):
    def test_before_and_after_the_pr_exists(self):
        self.assertEqual(prs.artifact_title("feature/x"), "PR Report: feature/x (no PR yet)")
        self.assertEqual(
            prs.artifact_title("feature/x", "https://github.com/o/r/pull/42"), "#42 PR Report: feature/x"
        )


def meta():
    return {
        "title": "T",
        "summary": "S",
        "impact": [],
        "branch": "feature/x",
        "base": "origin/refactor/v2-migration",
        "head": "abc1234",
        "pr": None,
        "generated": "2026-12-05 00:00 UTC",
    }


@unittest.skipUnless(HAS_OPENPYXL, "openpyxl not installed")
class OutputTest(unittest.TestCase):
    def build(self, n):
        mapping, problems = prs.validate_notes(n, FILES)
        self.assertEqual(problems, [])
        tmp = Path(tempfile.mkdtemp())
        xlsx = tmp / "x.xlsx"
        prs.build_workbook(meta(), n, FILES, mapping, xlsx)
        page = tmp / "index.html"
        prs.write_page(meta(), n, FILES, mapping, page, xlsx)
        return xlsx, page

    def page_data(self, page):
        text = page.read_text(encoding="utf-8")
        raw = re.search(r'<script id="review-data" type="application/json">(.*?)</script>', text, re.S).group(1)
        return text, json.loads(raw)

    def test_workbook_sheets_follow_review_order(self):
        xlsx, _ = self.build(notes())
        wb = openpyxl.load_workbook(xlsx)
        self.assertEqual(wb.sheetnames, ["Summary", "Code changes", "Changed screens", "Test cases", "Requirements"])

    def test_test_sheet_has_one_row_per_scenario(self):
        n = notes(tests={"scenarios": [scenario(id="x"), scenario(id="y", status="fail")]})
        xlsx, _ = self.build(n)
        ts = openpyxl.load_workbook(xlsx)["Test cases"]
        self.assertEqual([c.value for c in ts[1]], prs.TEST_HEADERS)
        self.assertEqual([ts.cell(row=r, column=2).value for r in (2, 3)], ["y", "x"])

    def test_code_sheet_lists_every_file_and_highlights_security(self):
        n = notes(
            {"app/src/main/A.kt": {"security": [{"severity": "high", "point": "Leaks the PIN."}], "concerns": ["Fix it."]}}
        )
        xlsx, _ = self.build(n)
        cs = openpyxl.load_workbook(xlsx)["Code changes"]
        values = [str(c.value) for row in cs.iter_rows() for c in row if c.value is not None]
        self.assertTrue(any("Leaks the PIN." in v for v in values))
        self.assertTrue(any("Fix it." in v for v in values))
        for _, path, *_ in FILES:
            self.assertTrue(any(v.startswith(path) for v in values), path)

    def test_page_tabs_follow_review_order_and_carry_the_data(self):
        n = notes({"app/src/main/A.kt": {"concerns": ["Open."], "resolved": ["Was wrong, now fixed."]}})
        _, page = self.build(n)
        text, data = self.page_data(page)
        self.assertIn('role="tablist"', text)
        order = [text.index(f'id="tab-{t}"') for t in ("code", "screens", "tests")]
        self.assertEqual(order, sorted(order))
        self.assertEqual(len(data["scenarios"]), 1)
        self.assertEqual(len(data["files"]), len(FILES))
        entry = next(f for f in data["files"] if f["path"] == "app/src/main/A.kt")
        self.assertEqual(entry["concerns"], ["Open."])
        self.assertEqual(entry["resolved"], ["Was wrong, now fixed."])
        self.assertTrue(data["meta"]["xlsxBase64"])

    def test_markup_in_notes_cannot_break_out_of_the_data_block(self):
        n = notes({"app/src/main/A.kt": {"concerns": ["</script><script>alert(1)</script>"]}})
        _, page = self.build(n)
        text, data = self.page_data(page)
        self.assertEqual(text.count("</script>"), 2)
        entry = next(f for f in data["files"] if f["path"] == "app/src/main/A.kt")
        self.assertEqual(entry["concerns"], ["</script><script>alert(1)</script>"])


class TemplateTest(unittest.TestCase):
    def test_template_lists_every_file_and_check_but_does_not_validate_until_filled(self):
        skeleton = prs.template_notes(FILES, "feature/x")
        self.assertEqual(set(skeleton["security"]), set(prs.SECURITY_CHECKS))
        self.assertEqual(len(skeleton["files"]), len(FILES))
        self.assertTrue(problems_of(copy.deepcopy(skeleton)))


if __name__ == "__main__":
    unittest.main()
