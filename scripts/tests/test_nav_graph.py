"""Tests for scripts/nav-graph.py (screen navigation graph of the UI/UX Design Audit)."""

import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("nav_graph", Path(__file__).resolve().parent.parent / "nav-graph.py")
ng = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ng)

SPEC = {
    "screens": [
        {"id": "a", "title": "A", "status": "updated", "col": 0, "row": 0},
        {"id": "b", "title": "B", "status": "new", "col": 1, "row": 0},
        {"id": "c", "title": "C", "col": 0, "row": 1},
    ],
    "popups": [
        {"id": "p1", "title": "Sheet", "kind": "sheet", "status": "new", "parent": "b"},
        {"id": "p2", "title": "Dialog", "kind": "dialog", "parent": "b"},
    ],
    "edges": [{"from": "a", "to": "b", "label": "1 · Open"}, {"from": "b", "to": "p1", "label": "2 · More"}],
}


def load(data):
    with tempfile.TemporaryDirectory() as d:
        path = Path(d) / "g.json"
        path.write_text(json.dumps(data))
        return ng.load(path)


class LayoutTest(unittest.TestCase):
    def test_screens_are_taller_than_popups_and_aligned_on_the_grid(self):
        nodes = ng.layout(SPEC)
        self.assertGreater(nodes["a"]["h"], nodes["p1"]["h"] * 2)
        self.assertEqual(nodes["a"]["y"], nodes["b"]["y"])
        self.assertEqual(nodes["a"]["x"], nodes["c"]["x"])

    def test_popups_stack_below_their_parent_and_share_its_centre(self):
        nodes = ng.layout(SPEC)
        self.assertGreater(nodes["p1"]["y"], nodes["b"]["y"] + nodes["b"]["h"])
        self.assertGreater(nodes["p2"]["y"], nodes["p1"]["y"] + nodes["p1"]["h"])
        centre = lambda n: n["x"] + n["w"] / 2
        self.assertEqual(centre(nodes["p1"]), centre(nodes["b"]))
        self.assertEqual(centre(nodes["p2"]), centre(nodes["b"]))

    def test_a_row_makes_room_for_the_tallest_popup_stack(self):
        nodes = ng.layout(SPEC)
        self.assertGreater(nodes["c"]["y"], nodes["p2"]["y"] + nodes["p2"]["h"])


class ValidationTest(unittest.TestCase):
    def fails(self, data):
        with self.assertRaises(SystemExit):
            load(data)

    def test_valid_spec_loads_and_renders_svg(self):
        svg = ng.render(load(SPEC))
        self.assertTrue(svg.startswith("<svg") and svg.rstrip().endswith("</svg>"))
        self.assertIn("1 · Open", svg)

    def test_bad_specs_fail(self):
        self.fails({"screens": []})
        self.fails({**SPEC, "screens": SPEC["screens"] + [{"id": "a", "title": "dup", "col": 5, "row": 5}]})
        self.fails({**SPEC, "screens": SPEC["screens"] + [{"id": "d", "title": "same cell", "col": 0, "row": 0}]})
        self.fails({**SPEC, "popups": [{"id": "x", "title": "X", "parent": "nope"}]})
        self.fails({**SPEC, "edges": [{"from": "a", "to": "zzz"}]})
        self.fails({**SPEC, "screens": [{**SPEC["screens"][0], "status": "weird"}] + SPEC["screens"][1:]})

    def test_markup_in_titles_is_escaped(self):
        data = {**SPEC, "screens": [{**SPEC["screens"][0], "title": "<script>x</script>"}] + SPEC["screens"][1:]}
        self.assertNotIn("<script>", ng.render(load(data)))


class EmbedTest(unittest.TestCase):
    DOC = "# Audit\n\n<!-- nav-graph\n" + json.dumps(SPEC) + "\n-->\n\nafter\n"

    def test_embed_draws_the_svg_right_after_the_spec_comment(self):
        out = ng.embed(self.DOC)
        self.assertIn("<!-- nav-graph:begin -->\n<svg", out)
        self.assertLess(out.index("-->"), out.index("<svg"))
        self.assertTrue(out.rstrip().endswith("after"))
        self.assertNotIn("\n\n", out[out.index("<svg"):out.index("nav-graph:end")])

    def test_embed_is_idempotent_and_replaces_the_old_drawing(self):
        once = ng.embed(self.DOC)
        self.assertEqual(ng.embed(once), once)
        edited = once.replace('"title": "A"', '"title": "Renamed"')
        self.assertIn("Renamed", ng.embed(edited))
        self.assertEqual(ng.embed(edited).count("nav-graph:begin"), 1)

    def test_embed_needs_a_valid_spec_comment(self):
        with self.assertRaises(SystemExit):
            ng.embed("# no spec here")
        with self.assertRaises(SystemExit):
            ng.embed("<!-- nav-graph\n{not json}\n-->")


if __name__ == "__main__":
    unittest.main()
