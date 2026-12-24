"""Tests for scripts/pipeline-review.py (pipeline skill, "Gates and bypass").

Run: python3 -m unittest discover -s scripts/tests -v
"""

import importlib.util
import json
import re
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent.parent / "pipeline-review.py"
spec = importlib.util.spec_from_file_location("pipeline_review", SCRIPT)
pr = importlib.util.module_from_spec(spec)
spec.loader.exec_module(pr)


def session(files):
    root = Path(tempfile.mkdtemp())
    for name, content in files.items():
        path = root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        if isinstance(content, bytes):
            path.write_bytes(content)
        else:
            path.write_text(content, encoding="utf-8")
    return root


STAGE1 = "# Audit\n\n> Run: b · Requirement: REQ-LOG-3 · Size: small\n\n![after](design/a-home.png)\n"
STAGE3 = (SCRIPT.parents[1] / ".agents/skills/pipeline/examples/audit-stage-3.sample.md").read_text(encoding="utf-8")


class CollectTest(unittest.TestCase):
    def test_audit_documents_are_collected_in_gate_order(self):
        s = session({"audit-final.md": "w", "audit-stage-3-design.md": "d", "audit-stage-3.md": STAGE3,
                     "audit-stage-1.md": "y", "audit-stage-2.md": "old", "status.md": "z"})
        docs, problems = pr.collect(s)
        self.assertEqual(problems, [])
        self.assertEqual(
            [d["file"] for d in docs],
            ["audit-stage-1.md", "audit-stage-3.md", "audit-stage-3-design.md", "audit-final.md"],
        )

    def test_tabs_are_named_after_their_gate(self):
        s = session({"audit-final.md": "w", "audit-stage-3-design.md": "d", "audit-stage-3.md": STAGE3, "audit-stage-1.md": "y"})
        docs, _ = pr.collect(s)
        self.assertEqual(
            [d["label"] for d in docs],
            ["Requirement Audit", "Technical Solution Audit", "UI/UX Design Audit", "PR Report"],
        )

    def test_no_audit_document_fails(self):
        _, problems = pr.collect(session({"status.md": "z"}))
        self.assertTrue(any("no audit document" in p for p in problems))

    def test_technical_audit_needs_its_external_interaction_diagram(self):
        _, problems = pr.collect(session({"audit-stage-3.md": "# Solution"}))
        self.assertTrue(any("no <!-- interaction-graph" in p for p in problems))

    def test_technical_audit_diagram_must_match_its_spec(self):
        edited = STAGE3.replace('"text": "profile_name"', '"text": "profile_title"')
        self.assertNotEqual(edited, STAGE3)
        _, problems = pr.collect(session({"audit-stage-3.md": edited}))
        self.assertTrue(any("not drawn from its current spec" in p for p in problems))

    def test_embedded_images_must_exist_in_the_session_folder(self):
        docs, problems = pr.collect(session({"audit-stage-1.md": STAGE1, "design/a-home.png": b"png"}))
        self.assertEqual(problems, [])
        self.assertEqual(docs[0]["images"], ["design/a-home.png"])
        _, problems = pr.collect(session({"audit-stage-1.md": STAGE1}))
        self.assertTrue(any("missing image: design/a-home.png" in p for p in problems))

    def test_images_outside_the_folder_or_remote_fail(self):
        text = "![a](../x.png) ![b](https://example.com/b.png) <img src=\"data:image/png;base64,AA\">"
        _, problems = pr.collect(session({"audit-stage-1.md": text}))
        self.assertTrue(any("outside the session folder" in p for p in problems))
        self.assertEqual(sum("not https://" in p or "not data:" in p for p in problems), 2)

    def test_claude_links_are_refused(self):
        text = "Canvas: https://claude.ai/artifact/abc"
        _, problems = pr.collect(session({"audit-stage-1.md": text}))
        self.assertTrue(any("claude.ai link" in p for p in problems))


class TitleTest(unittest.TestCase):
    def test_requirement_id_is_read_from_the_documents(self):
        docs, _ = pr.collect(session({"audit-stage-1.md": STAGE1, "design/a-home.png": b"png"}))
        self.assertEqual(pr.requirement_id(docs), "REQ-LOG-3")

    def test_requirement_id_is_read_from_the_requirement_section(self):
        text = "# Requirement Audit\n\n## 4. The requirement\n\n**Requirement:** `REQ-HIS-1` · full text: `x.md`\n"
        docs, _ = pr.collect(session({"audit-stage-1.md": text}))
        self.assertEqual(pr.requirement_id(docs), "REQ-HIS-1")
        self.assertEqual(pr.requirement_id(docs, "REQ-X-1"), "REQ-X-1")

    def test_one_title_per_run(self):
        self.assertEqual(pr.artifact_title("feature/x", "REQ-LOG-3"), "Pipeline review — REQ-LOG-3 feature/x")
        self.assertEqual(pr.artifact_title("feature/x"), "Pipeline review — feature/x")


class SessionTest(unittest.TestCase):
    def test_latest_session_by_updated_header(self):
        work = Path(tempfile.mkdtemp())
        for name, updated in (("b--one", "2026-12-01T10:00Z"), ("b--two", "2026-12-03T10:00Z"), ("c--x", "2027-01-01T00:00Z")):
            (work / name).mkdir()
            (work / name / "status.md").write_text(f"---\nupdated: {updated}\n---\n", encoding="utf-8")
        self.assertEqual(pr.latest_session("b", work).name, "b--two")
        self.assertIsNone(pr.latest_session("none", work))


class SiteTest(unittest.TestCase):
    def test_site_copies_images_and_embeds_documents_safely(self):
        text = STAGE1 + "\n</script><script>alert(1)</script>\n"
        s = session({"audit-stage-1.md": text, "design/a-home.png": b"png"})
        docs, problems = pr.collect(s)
        self.assertEqual(problems, [])
        out = Path(tempfile.mkdtemp()) / "site"
        images = pr.write_site(s, docs, out, "T", "F")
        self.assertEqual(images, ["design/a-home.png"])
        self.assertEqual((out / "design/a-home.png").read_bytes(), b"png")
        page = (out / "index.html").read_text(encoding="utf-8")
        raw = re.search(r'<script id="review-data" type="application/json">(.*?)</script>', page, re.S).group(1)
        self.assertEqual(json.loads(raw)["docs"][0]["text"], text)
        self.assertIn('role="tablist"', page)
        self.assertIn(pr.MARKED, page)
        self.assertIn(pr.PURIFY, page)
        self.assertIn(pr.MERMAID, page)
        self.assertIn("language-mermaid", page)


BRN_STAGE1 = "# BRN-LOG-1 Recurring expenses — Stage 1: Requirement understanding\n\n## Initial idea\n"


class BrainstormTest(unittest.TestCase):
    def test_stage_documents_are_collected_in_stage_order_with_their_tabs(self):
        s = session({"brainstorm-stage-3.md": "c", "brainstorm-stage-2.md": "b", "brainstorm-stage-1.md": "a",
                     "audit-stage-1.md": "pipeline", "status.md": "z"})
        docs, problems = pr.collect(s, pr.BRAINSTORM_STAGES)
        self.assertEqual(problems, [])
        self.assertEqual([d["file"] for d in docs],
                         ["brainstorm-stage-1.md", "brainstorm-stage-2.md", "brainstorm-stage-3.md"])
        self.assertEqual([d["label"] for d in docs],
                         ["Problem & Goal", "Available Options", "Details & Final Approval"])

    def test_a_run_in_progress_shows_only_the_stages_reached(self):
        docs, problems = pr.collect(session({"brainstorm-stage-1.md": BRN_STAGE1}), pr.BRAINSTORM_STAGES)
        self.assertEqual(problems, [])
        self.assertEqual([d["label"] for d in docs], ["Problem & Goal"])

    def test_no_stage_document_fails(self):
        _, problems = pr.collect(session({"audit-stage-1.md": "pipeline only"}), pr.BRAINSTORM_STAGES)
        self.assertTrue(any("brainstorm-stage-1.md" in p for p in problems))

    def test_stage_documents_get_the_same_image_and_link_checks(self):
        text = BRN_STAGE1 + "![a](design/a-home.png) https://claude.ai/artifact/x"
        _, problems = pr.collect(session({"brainstorm-stage-2.md": text}), pr.BRAINSTORM_STAGES)
        self.assertTrue(any("missing image" in p for p in problems))
        self.assertTrue(any("claude.ai link" in p for p in problems))

    def test_brainstorm_id_and_topic_are_read_from_the_documents(self):
        docs, _ = pr.collect(session({"brainstorm-stage-1.md": BRN_STAGE1}), pr.BRAINSTORM_STAGES)
        self.assertEqual(pr.brainstorm_id(docs), ("BRN-LOG-1", "Recurring expenses"))
        self.assertEqual(pr.brainstorm_id(docs, "BRN-X-2", "Other"), ("BRN-X-2", "Other"))
        self.assertEqual(pr.brainstorm_id([]), (None, None))

    def test_brainstorm_id_ignores_titles_that_are_not_stage_documents(self):
        docs, _ = pr.collect(session({"brainstorm-stage-1.md": "# Notes\n\nBRN-LOG-1 mentioned in text"}), pr.BRAINSTORM_STAGES)
        self.assertEqual(pr.brainstorm_id(docs), (None, None))

    def test_titles_pair_project_and_branch_working_then_final(self):
        self.assertEqual(pr.brainstorm_title("feature/x", "BRN-LOG-1", "Recurring expenses"),
                         "Brainstorm review — Pro Expense · feature/x — BRN-LOG-1 Recurring expenses")
        self.assertEqual(pr.brainstorm_title("feature/x", "BRN-LOG-1", "Recurring expenses", final=True),
                         "Brainstorm — Pro Expense · feature/x — BRN-LOG-1 Recurring expenses")
        self.assertEqual(pr.brainstorm_title("feature/x"), "Brainstorm review — Pro Expense · feature/x")

    def test_pipeline_mode_is_unchanged_by_default(self):
        s = session({"brainstorm-stage-1.md": BRN_STAGE1, "audit-stage-1.md": "y"})
        docs, _ = pr.collect(s)
        self.assertEqual([d["file"] for d in docs], ["audit-stage-1.md"])


if __name__ == "__main__":
    unittest.main()
