// Tests for export-artboards.js. Run: node --test scripts/canvas-render/test/*.test.js
const assert = require("node:assert/strict");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");
const { test } = require("node:test");
const { flatten, parseArgs, exportArtboards } = require("../export-artboards.js");

const FIXTURES = path.join(__dirname, "fixtures");
const artboard = (body, props) =>
  `<x-dc><helmet><style>body{margin:0}</style></helmet>${body}</x-dc>` +
  (props ? `<script type="text/x-dc" data-dc-script data-props='${props}'></script>` : "");

test("flatten puts helmet in head and the artboard body in body", () => {
  const { html } = flatten(artboard("<div>hi</div>"));
  assert.match(html, /<head><meta charset="utf-8"><style>body\{margin:0\}<\/style><\/head>/);
  assert.match(html, /<body><div>hi<\/div><\/body>/);
  assert.doesNotMatch(html, /<helmet>/);
});

test("flatten reads $preview in any key order and among other props", () => {
  assert.deepEqual(flatten(artboard("<div/>", '{"$preview":{"width":390,"height":844}}')).preview, [390, 844]);
  assert.deepEqual(flatten(artboard("<div/>", '{"a":{"editor":"color"},"$preview":{"height":640,"width":360}}')).preview, [360, 640]);
});

test("flatten decodes HTML entities in data-props before parsing", () => {
  // The canvas format escapes ' as &#39;, & as &amp; and " inside JSON strings as \".
  const { preview } = flatten(artboard("<div/>", '{"t":{"default":"it&#39;s &amp; \\"x\\""},"$preview":{"width":10,"height":20}}'));
  assert.deepEqual(preview, [10, 20]);
});

test("flatten falls back to no size when $preview is missing or invalid", () => {
  assert.deepEqual(flatten(artboard("<div/>")).preview, []);
  assert.deepEqual(flatten(artboard("<div/>", '{"$preview":{"width":0,"height":20}}')).preview, []);
});

test("flatten rejects artboards that need the template runtime", () => {
  for (const body of ["<div>{{x}}</div>", "<sc-if value=\"{{a}}\"></sc-if>", "<sc-for list=\"{{l}}\"></sc-for>", "<dc-import name=\"A\"></dc-import>"]) {
    assert.throws(() => flatten(artboard(body)), /static artboard/);
  }
  assert.throws(() => flatten("<div>no x-dc</div>"), /no <x-dc> block/);
});

test("parseArgs separates paths from flag values", () => {
  assert.deepEqual(parseArgs(["in", "out", "--scale", "1", "--size", "360x640"]), { inDir: "in", outDir: "out", scale: 1, size: "360x640" });
  assert.deepEqual(parseArgs(["--size", "360x640", "in", "out"]), { inDir: "in", outDir: "out", scale: 2, size: "360x640" });
  assert.deepEqual(parseArgs(["in", "out"]), { inDir: "in", outDir: "out", scale: 2, size: null });
});

let hasPlaywright = true;
try {
  require.resolve("playwright");
} catch {
  hasPlaywright = false;
}

test("exports a fixture artboard to a PNG at its declared size and scale", { skip: !hasPlaywright && "playwright not installed" }, async () => {
  const out = fs.mkdtempSync(path.join(os.tmpdir(), "export-artboards-"));
  const { results, failed } = await exportArtboards({ inDir: FIXTURES, outDir: out, scale: 2, log: () => {} });
  assert.equal(failed, 0);
  assert.equal(results.length, 1);
  const png = fs.readFileSync(path.join(out, "Static.png"));
  assert.equal(png.toString("ascii", 1, 4), "PNG");
  assert.equal(png.readUInt32BE(16), 400);
  assert.equal(png.readUInt32BE(20), 240);
});
