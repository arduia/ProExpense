"""Tests for scripts/interaction-graph.py (external interaction diagram of the Technical Solution Audit)."""

import copy
import importlib.util
import json
import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

spec = importlib.util.spec_from_file_location("interaction_graph", Path(__file__).resolve().parent.parent / "interaction-graph.py")
ig = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ig)

SPEC = {
    "app": "Your profile",
    "changes": [
        {"surface": "database", "name": "version 2 → 3", "direction": "both", "compatibility": "migration",
         "note": "records are kept", "items": [{"change": "added", "text": "table profile"}]},
        {"surface": "network", "name": "POST /files", "direction": "both", "compatibility": "breaking", "note": "old files fail",
         "items": [{"change": "changed", "part": "request", "text": "name is required"},
                   {"change": "removed", "part": "response", "text": "legacyId"}]},
    ],
    "unchanged": ["preferences", "files", "backup", "push", "system"],
}


def edited(edit):
    data = copy.deepcopy(SPEC)
    edit(data)
    return data


def words(svg):
    return " ".join("".join(t.itertext()) for t in ET.fromstring(svg).iter("{http://www.w3.org/2000/svg}text"))


class ValidationTest(unittest.TestCase):
    def fails(self, edit, message):
        with self.assertRaises(SystemExit) as caught:
            ig.validate(edited(edit))
        self.assertIn(message, str(caught.exception))

    def test_every_surface_must_be_declared(self):
        self.fails(lambda d: d["unchanged"].remove("push"), "not declared: push")

    def test_a_surface_cannot_be_changed_and_unchanged(self):
        self.fails(lambda d: d["unchanged"].append("database"), "changed and unchanged: database")

    def test_a_change_says_what_happens_to_existing_users(self):
        self.fails(lambda d: d["changes"][0].pop("note"), "needs a note")
        self.fails(lambda d: d["changes"][0].pop("compatibility"), "compatibility must be one of")

    def test_a_change_names_what_changes(self):
        self.fails(lambda d: d["changes"][0].update(items=[]), "at least one item")
        self.fails(lambda d: d["changes"][0]["items"][0].update(change="tweaked"), "item change must be one of")

    def test_a_network_item_says_request_or_response(self):
        self.fails(lambda d: d["changes"][1]["items"][0].pop("part"), "item part must be one of")

    def test_unknown_surface_fails(self):
        self.fails(lambda d: d["changes"][0].update(surface="cloud"), "surface must be one of")


class RenderTest(unittest.TestCase):
    def test_diagram_shows_each_change_its_direction_and_compatibility(self):
        shown = words(ig.render(ig.validate(SPEC)))
        for expected in ("Database schema", "version 2 → 3", "table profile", "NEEDS MIGRATION", "writes →", "← reads",
                         "Request: name is required", "Response: legacyId", "BREAKING", "Existing users: records are kept"):
            self.assertIn(expected, shown)

    def test_headline_counts_surfaces_and_the_risky_ones(self):
        self.assertEqual(ig.summary(SPEC), "2 of 7 outside surfaces change · 1 breaking · 1 needing a migration")

    def test_two_endpoints_count_as_one_surface(self):
        data = edited(lambda d: d["changes"].append(d["changes"][1]))
        self.assertTrue(ig.summary(ig.validate(data)).startswith("2 of 7"))

    def test_one_way_change_draws_one_arrow(self):
        shown = words(ig.render(edited(lambda d: d["changes"][0].update(direction="out"))))
        self.assertIn("writes →", shown)
        self.assertNotIn("← reads", shown)

    def test_untouched_surfaces_are_listed(self):
        shown = words(ig.render(SPEC))
        self.assertIn("Checked, not touched", shown)
        self.assertIn("Push messages", shown)

    def test_no_external_change_says_so(self):
        data = ig.validate({"app": "New colours", "changes": [], "unchanged": list(ig.SURFACES)})
        shown = words(ig.render(data))
        self.assertIn("Nothing outside the app changes", shown)
        self.assertIn("New colours", shown)

    def test_long_text_wraps_and_the_card_grows(self):
        long = edited(lambda d: d["changes"][0]["items"][0].update(text="column " * 60))
        height = lambda data: int(re.search(r'height="(\d+)"', ig.render(data)).group(1))
        self.assertGreater(height(long), height(SPEC))
        self.assertTrue(all(len(row[3]) <= ig.NOTE_CHARS for row in ig.card_lines(long["changes"][0])))

    def test_markup_is_escaped(self):
        svg = ig.render(edited(lambda d: d["changes"][0]["items"][0].update(text="<script>x</script>")))
        self.assertNotIn("<script>", svg)


class EmbedTest(unittest.TestCase):
    DOC = "# Audit\n\n<!-- interaction-graph\n" + json.dumps(SPEC) + "\n-->\n\nafter\n"

    def test_embed_draws_right_after_the_spec_comment(self):
        out = ig.embed(self.DOC)
        self.assertIn("<!-- interaction-graph:begin -->\n<svg", out)
        self.assertTrue(out.endswith("<!-- interaction-graph:end -->\n\nafter\n"))
        self.assertNotIn("\n\n", out[out.index("<svg"):out.index("interaction-graph:end")])

    def test_embed_is_idempotent_and_replaces_the_old_drawing(self):
        once = ig.embed(self.DOC)
        self.assertEqual(ig.embed(once), once)
        again = ig.embed(once.replace('"text": "table profile"', '"text": "table avatar"'))
        self.assertIn(">table avatar<", again)
        self.assertNotIn(">table profile<", again)

    def test_embed_needs_a_valid_spec_comment(self):
        for document in ("# nothing", "<!-- interaction-graph\n{not json}\n-->"):
            with self.assertRaises(SystemExit):
                ig.embed(document)


class CommittedDocumentsTest(unittest.TestCase):
    PIPELINE = Path(__file__).resolve().parents[2] / ".agents" / "skills" / "pipeline"

    def test_sample_drawing_matches_its_spec(self):
        sample = (self.PIPELINE / "examples" / "audit-stage-3.sample.md").read_text(encoding="utf-8")
        self.assertEqual(ig.embed(sample), sample)

    def test_template_comment_is_a_valid_spec(self):
        ig.embed((self.PIPELINE / "templates" / "audit-stage-3.md").read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
