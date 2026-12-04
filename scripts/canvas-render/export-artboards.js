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
 */
const fs = require("fs");
const path = require("path");
const { chromium } = require("playwright");

function arg(name, fallback) {
  const i = process.argv.indexOf(`--${name}`);
  return i > 0 ? process.argv[i + 1] : fallback;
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

(async () => {
  const [inDir, outDir] = process.argv.slice(2).filter((a, i, all) => !a.startsWith("--") && !all[i - 1]?.startsWith("--"));
  if (!inDir || !outDir) {
    console.error("usage: export-artboards.js <dir-with-.dc.html> <out-dir> [--scale 2] [--size WxH]");
    process.exit(2);
  }
  const scale = Number(arg("scale", "2"));
  const forced = arg("size", null);
  fs.mkdirSync(outDir, { recursive: true });
  const files = fs.readdirSync(inDir).filter((f) => f.endsWith(".dc.html")).sort();
  if (!files.length) {
    console.error(`no .dc.html files in ${inDir}`);
    process.exit(1);
  }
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
      console.log(`exported ${out} (${width}x${height} @${scale}x)`);
    } catch (e) {
      failed += 1;
      console.error(`FAILED ${file}: ${e.message}`);
    }
  }
  await browser.close();
  process.exit(failed ? 1 : 0);
})();
