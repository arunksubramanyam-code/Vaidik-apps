const CACHE_NAME = 'arunodaya-studio-pwa-v43';
const ASSETS = [
  './',
  './index.html',
  './privacy.html',
  './styles.css',
  './ephemeris.js',
  './vedic.js',
  './shastric-filter.js',
  './avakahada.js',
  './muhurtha_rules_21.json',
  './profiles.js',
  './muhurtha-taxonomy.js',
  './muhurtha-wizard.js',
  './i18n-jyotisha.js',
  './i18n-extended.js',
  './i18n.js',
  './pitru-dosha.js',
  './janma-patrika.js',
  './ashtakavarga.js',
  './panchanga/types.js',
  './panchanga/lunar-times.js',
  './panchanga/drig-engine.js',
  './panchanga/siddhanta-engine.js',
  './panchanga/vakya-table.js',
  './panchanga/vakya-engine.js',
  './panchanga/festivals.js',
  './panchanga/icons.js',
  './panchanga/calendar.js',
  './daily-panchanga.js',
  './app.js',
  './script-converter.js',
  './case-id.js',
  './date-parser.js',
  './parihara-cases.js',
  './parihara-csv.js',
  './parihara-wizard-ui.js',
  './parihara.js',
  './manifest.webmanifest',
  './assets/hero-banner.jpg',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/apple-touch-icon.png',
  './icons/favicon-64.png',
  './fonts/playfair_display.ttf',
  './fonts/plus_jakarta_sans.ttf',
  './fonts/jetbrains_mono.ttf',
  './fonts/noto_serif.ttf',
  './fonts/noto_serif_kannada.ttf',
  './fonts/noto_serif_devanagari.ttf',
  './fonts/noto_sans_devanagari.ttf',
  './fonts/noto_sans_kannada.ttf',
  './fonts/noto_sans_telugu.ttf',
  './fonts/noto_serif_telugu.ttf',
  './fonts/noto_sans_tamil.ttf',
  './fonts/noto_serif_tamil.ttf'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(ASSETS)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((key) => key !== CACHE_NAME).map((key) => caches.delete(key)))
    ).then(() => self.clients.claim())
  );
});

function isCoreAppRequest(request, url) {
  if (request.mode === 'navigate') return true;
  if (url.origin !== self.location.origin) return false;
  return /\.(html|js|css|webmanifest)$/i.test(url.pathname) || url.pathname.endsWith('/');
}

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  const url = new URL(event.request.url);
  if (url.origin !== self.location.origin) {
    event.respondWith(fetch(event.request));
    return;
  }
  if (isCoreAppRequest(event.request, url)) {
    event.respondWith(
      fetch(event.request)
        .then((response) => {
          if (response && response.status === 200) {
            const copy = response.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
          }
          return response;
        })
        .catch(() => caches.match(event.request).then((cached) => cached || caches.match('./index.html')))
    );
    return;
  }
  event.respondWith(
    caches.match(event.request).then((cached) => {
      if (cached) return cached;
      return fetch(event.request).then((response) => {
        if (!response || response.status !== 200 || response.type !== 'basic') return response;
        const copy = response.clone();
        caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
        return response;
      }).catch(() => caches.match('./index.html'));
    })
  );
});
