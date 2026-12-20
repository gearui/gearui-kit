import {readFileSync} from "node:fs";
import assert from "node:assert/strict";
import {build} from "esbuild";
import {chromium} from "playwright-core";

const rows = readFileSync("../cases.csv", "utf8").trim().split(/\r?\n/).slice(1);
assert(rows.length);
const bundle = await build({entryPoints: ["App.jsx"], bundle: true, write: false});
const browser = await chromium.launch({executablePath: process.env.CHROME_BIN});
try {
  const page = await browser.newPage();
  page.setDefaultTimeout(3000);
  await page.setContent('<main style="position:relative"></main>');
  await page.addScriptTag({content: bundle.outputFiles[0].text});
  for (const [index, row] of [...rows, rows[0]].entries()) {
    const [width, left, right, rtl, ...expected] = row.split(",").slice(1).map(Number);
    await page.evaluate(props => {
      document.querySelector("main").style.width = props.width + "px";
      window.arrange(props);
    }, {width, left, right, rtl});
    await page.waitForSelector('section[data-width="' + width + '"][dir="' +
      (rtl ? 'rtl' : 'ltr') + '"]', {state: "attached"});
    const editor = page.locator("textarea");
    if (!index) await editor.fill("draft");
    assert.equal(await editor.inputValue(), "draft", row);
    const actual = await page.evaluate(() => ["nav", "textarea"].flatMap(tag => {
      const node = document.querySelector(tag);
      return node ? [node.offsetLeft, node.offsetWidth] : [-1, 0];
    }));
    assert.deepEqual(actual, expected, row);
  }
  console.log(browser.version(), rows.length, "cases + return passed");
} finally {
  await browser.close();
}
