#!/usr/bin/env node
/*
 * Export Design canvas artboards (.dc.html files) to PNG images.
 *
 * Used by the design-spec-refinement skill (pipeline stage 2) to fetch refined designs and their
 * stress variants into the repository. Each artboard is rendered at the size it declares in its
 * data-props "$preview" (or --size), with fonts loaded, at 2x for people to read.
 *
 *   node scripts/canvas-render/export-artboards.js <dir-with-.dc.html> <out-dir> [--scale 2] [--size 390x844]
 *
 * Only static artboards are supported: the <x-dc> body is rendered as plain HTML, so {{holes}},
 * <sc-if>, <sc-for> and <dc-import> must not be used in exported artboards.
 *
 * Artboards are fixed-size by design: each renders at its own $preview size and does not reflow.
 * --size only changes the viewport (a smaller one crops, a larger one adds blank space), so a
 * layout at another width is only seen if an artboard is drawn at that width — the stress variants
 * of the design-spec-refinement skill exist for that reason.
 *
 * Tests: node --test scripts/canvas-render/test/*.test.js
 */
const fs = require("fs");
const path = require("path");

function parseArgs(argv) {
  const flags = {};
  const positional = [];
  for (let i = 0; i < argv.length; i += 1) {
    if (argv[i].startsWith("--")) {
      flags[argv[i].slice(2)] = argv[i + 1];
      i += 1;
    } else {
      positional.push(argv[i]);
    }
  }
  return { inDir: positional[0], outDir: positional[1], scale: Number(flags.scale || "2"), size: flags.size || null };
}

function flatten(source) {
  const body = (source.match(/<x-dc>([\s\S]*?)<\/x-dc>/) || [])[1];
  if (!body) throw new Error("no <x-dc> block");
  const helmet = (body.match(/<helmet>([\s\S]*?)<\/helmet>/) || [, ""])[1];
  const content = body.replace(/<helmet>[\s\S]*?<\/helmet>/, "");
  if (/\{\{|<sc-if|<sc-for|<dc-import/.test(content)) {
    throw new Error("uses template features ({{ }}, sc-if, sc-for, dc-import); export needs a static artboard");
  }
  let preview = [];
  const props = source.match(/data-props='([^']*)'/);
  if (props) {
    const decoded = props[1].replace(/&#39;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, "&");
    const size = (JSON.parse(decoded) || {}).$preview;
    if (size && Number(size.width) > 0 && Number(size.height) > 0) preview = [Number(size.width), Number(size.height)];
  }
  return { html: `<!doctype html><html><head><meta charset="utf-8">${helmet}</head><body>${content}</body></html>`, preview };
}

async function exportArtboards({ inDir, outDir, scale = 2, size = null, log = console.log }) {
  const { chromium } = require("playwright");
  fs.mkdirSync(outDir, { recursive: true });
  const files = fs.readdirSync(inDir).filter((f) => f.endsWith(".dc.html")).sort();
  if (!files.length) throw new Error(`no .dc.html files in ${inDir}`);
  const forced = size;
  const results = [];
  const browser = await chromium.launch();
  let failed = 0;
  for (const file of files) {
    try {
      const { html, preview } = flatten(fs.readFileSync(path.join(inDir, file), "utf8"));
      const [width, height] = forced ? forced.split("x").map(Number) : preview.length ? preview : [390, 844];
      const page = await browser.newPage({ viewport: { width, height }, deviceScaleFactor: scale });
      await page.setContent(html, { waitUntil: "networkidle", timeout: 20000 });
      await page.evaluate(() => document.fonts.ready);
      const out = path.join(outDir, file.replace(/\.dc\.html$/, ".png"));
      await page.screenshot({ path: out });
      await page.close();
      results.push({ file, out, width, height });
      log(`exported ${out} (${width}x${height} @${scale}x)`);
    } catch (e) {
      failed += 1;
      results.push({ file, error: e.message });
      log(`FAILED ${file}: ${e.message}`);
    }
  }
  await browser.close();
  return { results, failed };
}

module.exports = { flatten, parseArgs, exportArtboards };

if (require.main === module) {
  const args = parseArgs(process.argv.slice(2));
  if (!args.inDir || !args.outDir) {
    console.error("usage: export-artboards.js <dir-with-.dc.html> <out-dir> [--scale 2] [--size WxH]");
    process.exit(2);
  }
  exportArtboards(args)
    .then(({ failed }) => process.exit(failed ? 1 : 0))
    .catch((e) => {
      console.error(e.message);
      process.exit(1);
    });
}
