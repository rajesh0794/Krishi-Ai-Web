// Fixed publisher feeds only: never proxy an arbitrary URL supplied by a visitor.
const FEEDS = {
  latest: 'https://agriculture.economictimes.indiatimes.com/rss/recentstories',
  markets: 'https://agriculture.economictimes.indiatimes.com/rss/markets-and-trade',
  policy: 'https://agriculture.economictimes.indiatimes.com/rss/policy-and-rural-economy',
  inputs: 'https://agriculture.economictimes.indiatimes.com/rss/inputs-and-supply-chains',
  technology: 'https://agriculture.economictimes.indiatimes.com/rss/agri-tech-and-innovation',
};
const MAX_BYTES = 1024 * 1024;

export default async function handler(req, res) {
  if (req.method !== 'GET') { res.statusCode = 405; res.setHeader('Allow', 'GET'); res.end('Method not allowed'); return; }
  const category = new URL(req.url, 'http://localhost').searchParams.get('category') || 'latest';
  if (!Object.hasOwn(FEEDS, category)) { res.statusCode = 400; res.end('Invalid category'); return; }
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 8000);
  try {
    const upstream = await fetch(FEEDS[category], { signal: controller.signal, redirect: 'error', headers: { Accept: 'application/rss+xml, application/xml, text/xml' } });
    if (!upstream.ok || !upstream.body) throw new Error('Feed unavailable');
    if (Number(upstream.headers.get('content-length') || 0) > MAX_BYTES) throw new Error('Feed too large');
    const reader = upstream.body.getReader();
    const chunks = []; let bytes = 0;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      bytes += value.byteLength;
      if (bytes > MAX_BYTES) { await reader.cancel(); throw new Error('Feed too large'); }
      chunks.push(value);
    }
    const xml = Buffer.concat(chunks.map(chunk => Buffer.from(chunk))).toString('utf8');
    if (!/<rss(?:\s|>)/i.test(xml) || /<!DOCTYPE|<!ENTITY/i.test(xml)) throw new Error('Unexpected feed');
    res.statusCode = 200;
    res.setHeader('Content-Type', 'application/rss+xml; charset=utf-8');
    res.setHeader('Cache-Control', 'public, max-age=0, s-maxage=600, stale-while-revalidate=300');
    res.end(xml);
  } catch {
    res.statusCode = 502;
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.setHeader('Cache-Control', 'no-store');
    res.end(JSON.stringify({ error: 'Agriculture news is temporarily unavailable. Please try again later.' }));
  } finally { clearTimeout(timeout); }
}
