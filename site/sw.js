// Keeps what has been seen, so the site also opens offline.
// Pictures and fonts come from the cache first, everything else from the network first.
// A page that takes longer than HEAD_START opens from the cache, and its new version is saved for the next visit.
// index.html itself shows the saved collection while it waits for the new one.
const PREFIX = 'artwork-collector-';
const CACHE = PREFIX + 'v1';
const HEAD_START = 1000; // ms, so that a normal connection always gets the newest page
const FONTS = ['figtree-latin', 'figtree-latin-ext', 'jetbrains-mono-latin', 'jetbrains-mono-latin-ext'].map((f) => 'fonts/' + f + '.woff2');

self.addEventListener('install', (e) => {
  self.skipWaiting();
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(['./', 'data/collection.json', ...FONTS])));
});

self.addEventListener('activate', (e) => {
  e.waitUntil(caches.keys()
    .then((keys) => Promise.all(keys.filter((k) => k.startsWith(PREFIX) && k !== CACHE).map((k) => caches.delete(k))))
    .then(() => self.clients.claim()));
});

const fromNetwork = async (req) => {
  const res = await fetch(req);
  if (res.ok || res.type === 'opaque') {
    const copy = res.clone();
    caches.open(CACHE).then((c) => c.put(req, copy)).catch(() => {}); // a full cache must not break the page
  }
  return res;
};

const pageWithoutWaiting = async (req, network) => {
  const quick = await Promise.race([network.catch(() => null), new Promise((r) => setTimeout(r, HEAD_START))]);
  return quick || (await caches.match(req, { ignoreSearch: true })) || network;
};

self.addEventListener('fetch', (e) => {
  const req = e.request, url = new URL(req.url), scope = self.registration.scope;
  if (req.method !== 'GET') return;
  if (url.href.startsWith(scope + 'images/') || url.href.startsWith(scope + 'fonts/')) {
    e.respondWith(caches.match(req).then((hit) => hit || fromNetwork(req)));
  } else if (req.mode === 'navigate' && url.href.startsWith(scope)) {
    const network = fromNetwork(req);
    e.waitUntil(network.catch(() => {})); // finish saving the new version after the page has opened
    e.respondWith(pageWithoutWaiting(req, network));
  } else if (url.href.startsWith(scope)) {
    e.respondWith(fromNetwork(req).catch(async (err) => {
      const hit = await caches.match(req, { ignoreSearch: true });
      if (hit) return hit;
      throw err;
    }));
  }
});
