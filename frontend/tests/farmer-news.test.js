import test from 'node:test';
import assert from 'node:assert/strict';
import handler from '../api/farmer-news.js';

function response() {
  return { statusCode: 200, headers: {}, setHeader(name, value) { this.headers[name] = value; }, end(value) { this.body = value; } };
}
test('allows only supported topic feeds and GET requests', async () => {
  const badTopic = response(); await handler({ method: 'GET', url: '/?category=https://example.com' }, badTopic);
  assert.equal(badTopic.statusCode, 400);
  const badMethod = response(); await handler({ method: 'POST', url: '/' }, badMethod);
  assert.equal(badMethod.statusCode, 405);
});
test('returns the selected RSS feed with cache headers', async () => {
  const original = globalThis.fetch;
  let requested;
  globalThis.fetch = async (url) => { requested = url; return new Response('<rss version="2.0"><channel><item><title>Farm headline</title></item></channel></rss>', { status: 200 }); };
  try {
    const res = response(); await handler({ method: 'GET', url: '/?category=markets' }, res);
    assert.equal(res.statusCode, 200); assert.match(requested, /\/rss\/markets-and-trade$/);
    assert.match(res.headers['Content-Type'], /rss\+xml/); assert.match(res.headers['Cache-Control'], /s-maxage=600/);
  } finally { globalThis.fetch = original; }
});
test('rejects invalid or unsafe upstream responses', async () => {
  const original = globalThis.fetch;
  globalThis.fetch = async () => new Response('<!DOCTYPE rss><rss></rss>', { status: 200 });
  try { const res = response(); await handler({ method: 'GET', url: '/' }, res); assert.equal(res.statusCode, 502); assert.equal(res.headers['Cache-Control'], 'no-store'); }
  finally { globalThis.fetch = original; }
});
