// Exercise the actual Kuikly host and business bundle, including keyboard focus.
import assert from 'node:assert/strict';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

const { chromium } = process.env.PLAYWRIGHT_PATH
  ? await import(pathToFileURL(path.join(process.env.PLAYWRIGHT_PATH, 'index.mjs')).href)
  : await import('playwright');

const base = process.argv[2] || 'http://127.0.0.1:8081';
const browser = await chromium.launch({ executablePath: process.env.CHROME_BIN });
try {
  const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
  page.setDefaultTimeout(8000);
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await page.goto(new URL('/?route=navigator-v1-demo&theme=light&lang=zh-Hans', base).href);
  const label = text => page.getByText(text, { exact: true }).first();
  await label('push dirty_editor').click();

  // Kuikly forwards taps through a canvas over the native input. The home
  // search field can still be mounted beneath the navigator.
  const draft = page.getByPlaceholder('输入草稿');
  await draft.waitFor();
  await page.waitForFunction(e => e.getBoundingClientRect().left < 40, await draft.elementHandle());
  await page.waitForTimeout(350);
  const tap = async locator => {
    await locator.waitFor();
    const rect = await locator.boundingBox();
    await page.mouse.click(rect.x + rect.width / 2, rect.y + rect.height / 2);
  };
  await tap(draft);
  await page.waitForFunction(e => e === document.activeElement, await draft.elementHandle());
  await page.keyboard.type('abc');
  for (const width of [1024, 390]) {
    await page.setViewportSize({ width, height: 800 });
    await page.waitForFunction(w => innerWidth === w, width);
    await page.waitForTimeout(450);
    assert.equal(await draft.inputValue(), 'abc');
    assert.ok(await draft.evaluate(e => e === document.activeElement), 'resize lost focus');
  }
  await page.keyboard.type('d');
  assert.equal(await draft.inputValue(), 'abcd');

  const dialog = page.getByRole('dialog');
  await label('尝试返回').click();
  await dialog.waitFor();
  await page.waitForFunction(e => e.contains(document.activeElement), await dialog.elementHandle());
  await page.keyboard.press('Tab');
  assert.ok(await dialog.evaluate(e => e.contains(document.activeElement)), 'Tab escaped modal');
  await page.keyboard.press('Escape');
  await dialog.waitFor({ state: 'detached' });
  assert.equal(await draft.inputValue(), 'abcd');
  await label('尝试返回').click();
  await dialog.waitFor();
  await page.waitForTimeout(400);
  await tap(label('放弃并返回'));
  await draft.waitFor({ state: 'detached' });
  await label('removed dirty_editor#1').waitFor();
  assert.equal(await page.getByText('removed dirty_editor#1', { exact: true }).count(), 1);
  assert.deepEqual(errors, []);
  console.log('PASS editor: typing, resize, modal focus, Escape, draft recovery, single removal');

  await page.goto(new URL('/?route=bottomsheet&theme=light&lang=zh-Hans', base).href);
  const control = text => label(text).locator('xpath=ancestor-or-self::*[@tabindex="0"][1]');
  const launcher = control('嵌套面板');
  const opener = control('打开内层确认框');
  const layers = page.locator('[role="dialog"]');
  for (const [index, target] of [launcher, opener].entries()) {
    await target.focus();
    await page.keyboard.press('Enter');
    const layer = layers.nth(index);
    await layer.waitFor();
    // The host ignores activation while the overlay is entering.
    await page.waitForTimeout(500);
    await page.waitForFunction(e => e.contains(document.activeElement), await layer.elementHandle());
  }
  await label('关闭确认框？').waitFor();
  for (const [index, target] of [opener, launcher].entries()) {
    await page.keyboard.press('Escape');
    await layers.nth(1 - index).waitFor({ state: 'detached' });
    await page.waitForFunction(e => e === document.activeElement, await target.elementHandle());
    assert.equal(await layers.count(), 1 - index);
    // Separate back gestures across the exit transition.
    if (index === 0) await page.waitForTimeout(500);
  }
  await label('确认框关闭 1 次，面板关闭 1 次').waitFor();
  assert.deepEqual(errors, []);
  console.log('PASS nested overlays: one dismissal per Escape, opener focus restored, callbacks once');
} finally {
  await browser.close();
}
