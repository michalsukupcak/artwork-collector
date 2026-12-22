// Keeps what has been seen, so the site and the Android app also open offline.
// The page and the collection come from the network first; pictures and fonts from the cache first.
const PREFIX = 'artwork-collector-';
const CACHE = PREFIX + 'v1';
const FONTS = ['https://fonts.googleapis.com', 'https://fonts.gstatic.com'];

self.addEventListener('install', (e) => {
  self.skipWaiting();
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(['./', 'data/collection.json'])));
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

self.addEventListener('fetch', (e) => {
  const req = e.request, url = new URL(req.url), scope = self.registration.scope;
  if (req.method !== 'GET') return;
  if (FONTS.includes(url.origin) || url.href.startsWith(scope + 'images/')) {
    e.respondWith(caches.match(req).then((hit) => hit || fromNetwork(req)));
  } else if (url.href.startsWith(scope)) {
    e.respondWith(fromNetwork(req).catch(async (err) => {
      const hit = await caches.match(req, { ignoreSearch: true });
      if (hit) return hit;
      throw err;
    }));
  }
});
