// What people do on the site every day, through the real page.
// The paintings are looked up in the built collection, so adding or hiding works doesn't break a test.
const { test, expect } = require('@playwright/test');
const fs = require('fs');
const path = require('path');
const collection = require('../_data/collection.json');

// The bucket, as the page asks for it. The tests answer in its place, so nothing here needs the internet.
const BUCKET = 'https://firebasestorage.googleapis.com/v0/b/artwork-collector.firebasestorage.app/o/';
const addressOf = (p) => BUCKET + encodeURIComponent(p) + '?alt=media';
const COLLECTION = addressOf('v1/collection.json');
const ANY_PICTURE = (url) => url.href.startsWith(BUCKET + 'pictures');
const PICTURE = fs.readFileSync(path.join(__dirname, 'picture.webp')); // 500 x 334 px, stands in for all of them
const headers = { 'Access-Control-Allow-Origin': '*' };
const givePicture = (r) => r.fulfill({ body: PICTURE, contentType: 'image/webp', headers });

const shown = (a) => Object.entries(a.works).filter(([, w]) => w.status !== 'hidden');
const inBrowsing = (a) => Object.entries(a.works).filter(([, w]) => w.status === 'browsing' && w.thumb);
const byYear = (list) => list.slice().sort(([, x], [, y]) => x.sortYear - y.sortYear);
const painter = collection.artists.find((a) => inBrowsing(a).length >= 3);
const [[slug, work], [slug2, work2]] = byYear(inBrowsing(painter));
const id = `${painter.id}/${slug}`, id2 = `${painter.id}/${slug2}`;
const withoutAccents = (s) => s.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
const card = (page, wid) => page.locator(`.wk[data-wid="${wid}"]`);
const viewer = (page) => page.getByRole('dialog');

let problems;
test.beforeEach(async ({ context, page, baseURL }) => {
  problems = [];
  await context.route((url) => url.href === COLLECTION, (r) => r.fulfill({ json: collection, headers }));
  await context.route(ANY_PICTURE, givePicture);
  // everything the site needs comes from the site itself or its bucket
  context.on('request', (r) => { if (!r.url().startsWith(baseURL) && !r.url().startsWith(BUCKET)) problems.push(`asked another site for ${r.url()}`); });
  page.on('console', (m) => { if (/Content Security Policy/.test(m.text())) problems.push(m.text()); });
  // a quick second click cuts the first page's animation short, which is fine
  page.on('pageerror', (e) => { if (!/^Transition was (skipped|aborted)/.test(e.message)) problems.push(e.message); });
});
test.afterEach(() => expect(problems, 'errors in the page').toEqual([]));

/** Opens the site with a changed copy of the collection. */
async function openWith(page, address, change) {
  const data = structuredClone(collection);
  change(data.artists.find((a) => a.id === painter.id).works);
  await page.route((url) => url.href === COLLECTION, (r) => r.fulfill({ json: data, headers }));
  await page.goto(address);
}

test('the home page shows every artist', async ({ page }) => {
  await page.goto('./');
  await expect(page.locator('#homeBody a.feat, #homeBody a.acard')).toHaveCount(collection.artists.length);
  for (const a of collection.artists) await expect(page.locator('#homeBody')).toContainText(a.artist.name);
});

test('the page uses its own fonts, and runs no script but its own', async ({ page }) => {
  await page.goto('./');
  await expect(page.locator('#homeBody a.feat').first()).toBeVisible();
  expect(await page.evaluate(async () => { await document.fonts.ready; return document.fonts.check('16px Figtree'); })).toBe(true);
  expect(await page.evaluate(() => [...document.fonts].filter((f) => f.status === 'loaded').map((f) => f.family))).toContain('Figtree');
  await page.evaluate(() => {
    document.body.insertAdjacentHTML('beforeend', '<img src="none.png" onerror="window.intruder = 1">');
    const s = document.createElement('script');
    s.textContent = 'window.intruder = 1';
    document.body.append(s);
  });
  await expect.poll(() => problems.length).toBeGreaterThanOrEqual(2); // the browser reported both
  expect(await page.evaluate(() => window.intruder)).toBeUndefined();
  problems = [];
});

test('every artist page opens with all its paintings', async ({ page }) => {
  await page.goto('./');
  for (const a of collection.artists) {
    await page.goto(`#artist--${a.id}`);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText(a.artist.name);
    await expect(page.locator('.wk')).toHaveCount(shown(a).length);
  }
});

test('a painting opens from the artist page, steps to the next one and closes', async ({ page }) => {
  await page.goto('./');
  await page.locator(`a[href="#artist--${painter.id}"]`).first().click();
  await card(page, id).locator('a.hit').click();
  await expect(viewer(page).getByRole('heading', { level: 2 })).toHaveText(work.title);
  await expect(page.locator('#vImg')).toBeVisible();
  await expect(page.locator('#vImg')).toHaveAttribute('src', addressOf((work.display || work.thumb).path));
  await expect(viewer(page).locator('dl a').first()).toHaveAttribute('href', work.source.pageUrl);
  await page.keyboard.press('ArrowRight');
  await expect(viewer(page).getByRole('heading', { level: 2 })).not.toHaveText(work.title);
  await expect(page).not.toHaveURL(new RegExp(`#work--${painter.id}--${slug}$`));
  await page.getByRole('button', { name: 'Close viewer' }).click();
  await expect(viewer(page)).toBeHidden();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(painter.artist.name);
});

test('search finds artists and paintings, also without accents', async ({ page }) => {
  await page.goto('./');
  const search = page.getByRole('searchbox');
  await search.fill(painter.artist.name.toUpperCase());
  await expect(page.locator('#homeBody a.feat')).toContainText([painter.artist.name]);
  const [a, [accented, w]] = collection.artists.flatMap((x) => inBrowsing(x).map((e) => [x, e]))
    .find(([, [, x]]) => /[éèüöäáí]/.test(x.originalTitle || ''));
  await search.fill(withoutAccents(w.originalTitle));
  await expect(card(page, `${a.id}/${accented}`)).toBeVisible();
  await search.fill('no such painting');
  await expect(page.locator('#homeBody')).toContainText('Nothing found');
});

test.describe('when pictures do not load', () => {
  test.use({ serviceWorkers: 'block' }); // it would answer from its cache

  test('the viewer says so, and Try again brings the painting', async ({ page }) => {
    let broken = true;
    await page.route(ANY_PICTURE, (r) => (broken ? r.abort() : givePicture(r)));
    await page.goto(`#work--${painter.id}--${slug}`);
    const message = viewer(page).getByText('The picture didn’t load. Check your connection and try again.');
    const again = viewer(page).getByRole('button', { name: 'Try again' });
    await expect(message).toBeVisible();
    await again.click();
    await expect(message).toBeVisible();
    await expect(again).toBeFocused();

    await page.keyboard.press('ArrowRight');
    await expect(viewer(page).getByRole('heading', { level: 2 })).not.toHaveText(work.title);
    await expect(again).toBeVisible();
    await page.keyboard.press('ArrowLeft');
    await expect(viewer(page).getByRole('heading', { level: 2 })).toHaveText(work.title);

    await expect(again).toBeVisible(); // or this picture would load by itself
    broken = false;
    await again.click();
    await expect(page.locator('#vImg')).toBeVisible();
    await expect(message).toBeHidden();
  });

  test('the cards in a grid say so, and still open and select', async ({ page }) => {
    await page.route((url) => url.href.startsWith(BUCKET + encodeURIComponent(`pictures/${id}/`)), (r) => r.abort());
    await page.goto(`#artist--${painter.id}`);
    await expect(card(page, id)).toContainText('Picture didn’t load');
    await expect(card(page, id2)).not.toContainText('Picture didn’t load');
    await card(page, id).locator('.mark').click();
    await expect(page.locator('#selCount')).toHaveText('1 selected');
    await card(page, id).locator('a.hit').click();
    await expect(viewer(page).getByRole('button', { name: 'Try again' })).toBeVisible();
  });

  test('the viewer shows whichever of the two sizes loads', async ({ page }) => {
    const small = addressOf(work.thumb.path), large = addressOf(`pictures/${id}/display-00000000.webp`);
    const change = (works) => { works[slug].display = { path: `pictures/${id}/display-00000000.webp`, w: 2560, h: 1710, bytes: 1 }; };
    let missing = small;
    await page.route(ANY_PICTURE, (r) => (r.request().url() === missing ? r.abort() : givePicture(r)));
    await openWith(page, `#work--${painter.id}--${slug}`, change);
    await expect(page.locator('#vImg')).toBeVisible();
    await expect(page.locator('#vImg')).toHaveAttribute('src', large);
    missing = large;
    await page.reload();
    await expect(page.locator('#vImg')).toBeVisible();
    await expect(page.locator('#vImg')).toHaveAttribute('src', small);
    await expect(viewer(page).getByRole('button', { name: 'Try again' })).toHaveCount(0);
  });
});

test('a search with many results draws the first ones, and the rest while scrolling', async ({ page }) => {
  const found = collection.artists.flatMap(shown).filter(([, w]) => /a/i.test(withoutAccents(w.title + (w.originalTitle || '')))).length;
  await page.goto('./');
  const search = page.getByRole('searchbox');
  // counted right after the key press, before anything can be added
  const drawn = await search.evaluate((q) => { q.value = 'a'; q.dispatchEvent(new Event('input')); return document.querySelectorAll('.wk').length; });
  expect(drawn).toBeGreaterThan(0);
  expect(drawn).toBeLessThan(100);
  await expect(page.locator('.rhead', { hasText: 'Works' })).toHaveText(`Works${found}`);

  await expect(async () => {
    await page.evaluate(() => scrollTo(0, document.documentElement.scrollHeight));
    expect(await page.locator('.wk').count()).toBeGreaterThanOrEqual(found);
  }).toPass({ intervals: [50] });
  const ids = await page.locator('.wk').evaluateAll((cards) => cards.map((c) => c.dataset.wid));
  expect(new Set(ids).size, 'each work once').toBe(found);
  expect(ids).toHaveLength(found);

  // opening a work far down and closing it leads back to the same place
  const last = page.locator('.wk a.hit').last();
  await last.scrollIntoViewIfNeeded();
  const place = await page.evaluate(() => scrollY);
  await last.click();
  await expect(viewer(page)).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(viewer(page)).toBeHidden();
  expect(await page.evaluate(() => scrollY)).toBe(place);
});

test('selected paintings become a request that can be copied', async ({ page }) => {
  await page.goto(`#artist--${painter.id}`);
  await card(page, id).locator('.mark').click();
  await card(page, id2).locator('.mark').click();
  await expect(page.locator('#selCount')).toHaveText('2 selected');
  const lines = `\n- ${id} | ${work.title} (${work.year})\n- ${id2} | ${work2.title} (${work2.year})`;
  const copied = () => page.evaluate(() => navigator.clipboard.readText());

  await page.getByRole('button', { name: 'Copy request' }).click();
  await expect(page.locator('#copyLbl')).toHaveText('Copied');
  expect(await copied()).toBe('Artwork Collector: move to Gallery (follow claude/procedures/add-artwork-to-gallery.md)' + lines);

  await page.getByRole('button', { name: 'Hide', exact: true }).click();
  await page.getByRole('button', { name: 'Copy request' }).click();
  await expect(page.locator('#copyLbl')).toHaveText('Copied');
  expect(await copied()).toBe('Artwork Collector: hide (follow claude/procedures/hide-artwork.md)' + lines);
});

test('bookmarks open the right page, also old and wrong ones', async ({ page }) => {
  await page.goto(`#work--${painter.id}--${slug}`);
  await expect(viewer(page).getByRole('heading', { level: 2 })).toHaveText(work.title);
  await page.goto('about:blank');
  await page.goto(`#/artist/${painter.id}`);
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(painter.artist.name);
  await page.goto('#artist--nobody');
  await expect(page.locator('#main')).toContainText('Artist not found');
  await page.goto(`#work--${painter.id}--nothing`);
  await expect(viewer(page)).toContainText('Work not found');
});

test('the chosen sorting is still there after a reload', async ({ page }) => {
  await page.goto('./');
  const surname = page.getByRole('button', { name: 'Surname' });
  await surname.click();
  await page.reload();
  await expect(surname).toHaveAttribute('aria-pressed', 'true');
  const first = collection.artists.map((a) => a.artist).sort((x, y) => x.sortName.localeCompare(y.sortName))[0];
  await expect(page.locator('#homeBody a.feat, #homeBody a.acard').first()).toContainText(first.name);
});

test('the timeline leads to an artist and a painting', async ({ page }) => {
  await page.goto('#timeline');
  await page.locator(`.tl-row[data-a="${painter.id}"]`).click();
  await expect(page.locator('.dot')).toHaveCount(shown(painter).length);
  await page.locator(`.dot[data-id="${id}"]`).click();
  await expect(page.locator('#tldPop')).toContainText(work.title);
  await page.locator('#tldPop').getByRole('link', { name: 'Open', exact: true }).click();
  await expect(viewer(page).getByRole('heading', { level: 2 })).toHaveText(work.title);
});

test('what has been seen opens without a connection', async ({ page, context }) => {
  await page.goto('./');
  await page.evaluate(() => navigator.serviceWorker.ready);
  await page.waitForFunction(() => navigator.serviceWorker.controller);
  await page.goto(`#work--${painter.id}--${slug}`);
  await expect(page.locator('#vImg')).toBeVisible();
  await page.waitForFunction((u) => caches.match(u), addressOf((work.display || work.thumb).path));
  await context.setOffline(true);
  await page.reload();
  await expect(viewer(page).getByRole('heading', { level: 2 })).toHaveText(work.title);
  await expect(page.locator('#vImg')).toBeVisible();
});

test('on a slow connection the saved copy comes first, and the update follows', async ({ page, context, baseURL }) => {
  // the longest page in a tall window: without its paintings it needs no scrolling, so the reader's place is easily lost
  const longest = collection.artists.reduce((a, b) => (shown(b).length > shown(a).length ? b : a));
  const [[first], [second, renamed]] = byYear(inBrowsing(longest));
  const firstId = `${longest.id}/${first}`, secondId = `${longest.id}/${second}`;
  await page.setViewportSize({ width: page.viewportSize().width, height: 1400 });
  await page.goto(`#artist--${longest.id}`);
  await page.evaluate(() => navigator.serviceWorker.ready);
  await page.waitForFunction(() => navigator.serviceWorker.controller);

  // from here on, the network answers only when the test says so
  let answer;
  const answered = new Promise((resolve) => { answer = resolve; });
  const news = structuredClone(collection);
  news.artists.find((a) => a.id === longest.id).works[second].title = 'Renamed since the last visit';
  await context.route(baseURL, async (r) => { await answered; await r.continue(); });
  await context.route((url) => url.href === COLLECTION, async (r) => { await answered; await r.fulfill({ json: news, headers }); });

  await page.reload({ waitUntil: 'commit' });
  await expect(card(page, secondId)).toContainText(renamed.title);
  await card(page, firstId).locator('.mark').click();
  await page.evaluate(() => scrollTo(0, 700));

  answer();
  await expect(card(page, secondId)).toContainText('Renamed since the last visit');
  await expect(page.locator('#selCount')).toHaveText('1 selected');
  expect(await page.evaluate(() => scrollY), 'the reader stays where they were').toBe(700);
});

test.describe('with a changed collection', () => {
  test.use({ serviceWorkers: 'block' }); // it would answer before the changed copy does

  test('a painting in Gallery has its badge and cannot be selected again', async ({ page }) => {
    await openWith(page, `#artist--${painter.id}`, (works) => { Object.assign(works[slug], { status: 'gallery', medium: 'Oil on canvas' }); });
    await expect(card(page, id)).toContainText('In Gallery');
    await expect(card(page, id).locator('.mark')).toHaveCount(0);
    await page.goto('#gallery');
    await card(page, id).locator('a.hit').click();
    await expect(viewer(page)).toContainText('Oil on canvas');
  });

  test('a hidden painting is only listed under Hidden', async ({ page }) => {
    await openWith(page, `#artist--${painter.id}`, (works) => { works[slug].status = 'hidden'; delete works[slug].thumb; });
    await expect(page.locator('.wk')).toHaveCount(shown(painter).length - 1);
    await expect(card(page, id)).toHaveCount(0);
    await page.goto(`#artist--${painter.id}--hidden`);
    await expect(page.locator('.hrow')).toContainText([work.title]);
    await page.goto(`#timeline--${painter.id}`);
    await expect(page.locator('.dot')).toHaveCount(shown(painter).length - 1);
  });

  test('a collection that cannot be reached is explained', async ({ page }) => {
    await page.route((url) => url.href === COLLECTION, (r) => r.abort());
    await page.goto('./');
    await expect(page.locator('#main')).toContainText('Try again later');
  });
});
