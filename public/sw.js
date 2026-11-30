// Service Worker for "تطبيق تنظيم دراسي"
const CACHE_NAME = 'study-organizer-cache-v1';

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => {
      return cache.addAll([
        '/',
        '/index.html',
        '/icon.svg',
        '/manifest.json'
      ]);
    })
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(self.clients.claim());
});

self.addEventListener('fetch', (event) => {
  event.respondWith(
    caches.match(event.request).then((response) => {
      return response || fetch(event.request).catch(() => caches.match('/index.html'));
    })
  );
});

// Alarm / notification trigger from background timer
self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SCHEDULE_ALARM') {
    const { title, delayMs, tag, url } = event.data;
    setTimeout(() => {
      self.registration.showNotification(title, {
        body: title,
        icon: '/icon.svg',
        badge: '/icon.svg',
        tag: tag || 'alarm',
        renotify: true,
        vibrate: [300, 150, 300, 150, 500],
        data: { url: url || '/' },
        actions: [{ action: 'stop', title: 'إيقاف' }]
      });
    }, delayMs || 0);
  }
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const urlToOpen = (event.notification.data && event.notification.data.url) || '/';
  event.waitUntil(
    clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windowClients) => {
      for (let client of windowClients) {
        if ('focus' in client) {
          client.navigate(urlToOpen);
          return client.focus();
        }
      }
      if (clients.openWindow) {
        return clients.openWindow(urlToOpen);
      }
    })
  );
});
