import React, { useEffect, useMemo, useState } from 'react';
import { CalendarDays, ExternalLink, Leaf, Newspaper, RefreshCw, Search } from 'lucide-react';
import CropPageHero from '../mains/crop/CropPageHero';

const CATEGORIES = [
  { id: 'latest', label: 'Latest' },
  { id: 'markets', label: 'Markets & prices' },
  { id: 'policy', label: 'Schemes & policy' },
  { id: 'inputs', label: 'Farm inputs' },
  { id: 'technology', label: 'Farm technology' },
];

function parseFeed(xml) {
  if (/<!DOCTYPE|<!ENTITY/i.test(xml)) throw new Error('Invalid news feed.');
  const doc = new DOMParser().parseFromString(xml, 'application/xml');
  if (doc.querySelector('parsererror') || !doc.querySelector('rss')) throw new Error('Invalid news feed.');
  return Array.from(doc.querySelectorAll('channel > item')).map((item) => {
    const title = item.querySelector('title')?.textContent?.trim();
    const link = item.querySelector('link')?.textContent?.trim();
    const date = item.querySelector('pubDate')?.textContent?.trim();
    try {
      const url = new URL(link);
      if (!title || !['http:', 'https:'].includes(url.protocol)) return null;
      return { title, url: url.href, date };
    } catch { return null; }
  }).filter(Boolean);
}

function formatDate(value) {
  const date = new Date(value);
  return value && !Number.isNaN(date.getTime()) ? new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'Asia/Kolkata' }).format(date) : null;
}

export default function NewsForum() {
  const [category, setCategory] = useState('latest');
  const [query, setQuery] = useState('');
  const [articles, setArticles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reload, setReload] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true); setError(''); setArticles([]);
    fetch(`/api/farmer-news?category=${encodeURIComponent(category)}`, { signal: controller.signal })
      .then(async (response) => {
        if (!response.ok) throw new Error('Could not load agriculture headlines. Please try again.');
        return parseFeed(await response.text());
      })
      .then(setArticles)
      .catch((err) => { if (err.name !== 'AbortError') setError('Agriculture headlines are temporarily unavailable. Please try again later.'); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [category, reload]);

  const filteredArticles = useMemo(() => {
    const term = query.trim().toLocaleLowerCase();
    return term ? articles.filter(article => article.title.toLocaleLowerCase().includes(term)) : articles;
  }, [articles, query]);

  return <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20">
    <CropPageHero label="Agriculture news" title="News for your farming decisions." description="Explore recent agriculture headlines, market updates and policy news from an Indian farming news source." />
    <main className="relative z-10 mx-auto -mt-7 max-w-7xl px-4 pb-16 sm:px-6 sm:pb-20">
      <div className="rounded-3xl border border-emerald-900/10 bg-white p-5 shadow-xl shadow-emerald-950/5 sm:p-8">
        <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-[0.15em] text-emerald-700">Farmer news</p><h2 className="mt-2 text-2xl font-bold text-slate-900">Explore agriculture headlines</h2><p className="mt-2 text-sm text-slate-500">Stories are provided by ET Agriculture. Open a headline to read it at the source.</p></div><button type="button" onClick={() => setReload(value => value + 1)} disabled={loading} className="inline-flex items-center gap-2 rounded-xl border border-emerald-200 px-4 py-2.5 text-sm font-semibold text-emerald-800 hover:bg-emerald-50 disabled:opacity-50"><RefreshCw size={16} className={loading ? 'animate-spin' : ''} /> Refresh</button></div>
        <div className="mt-6 flex flex-wrap gap-2" aria-label="News topics">{CATEGORIES.map(topic => <button key={topic.id} type="button" aria-pressed={category === topic.id} onClick={() => { setCategory(topic.id); setQuery(''); }} className={`rounded-full px-4 py-2 text-xs font-semibold transition ${category === topic.id ? 'bg-emerald-800 text-white' : 'bg-slate-100 text-slate-600 hover:bg-emerald-50 hover:text-emerald-800'}`}>{topic.label}</button>)}</div>
        <div className="relative mt-5 max-w-xl"><Search size={17} className="pointer-events-none absolute left-4 top-1/2 -translate-y-1/2 text-slate-400" /><label className="sr-only" htmlFor="farmer-news-search">Search loaded headlines</label><input id="farmer-news-search" type="search" value={query} onChange={event => setQuery(event.target.value)} placeholder="Search headlines in this topic" className="w-full rounded-xl border border-slate-200 bg-slate-50 py-3 pl-11 pr-4 text-sm outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100" /></div>
        {loading ? <p role="status" className="py-16 text-center text-sm text-slate-500">Loading agriculture headlines…</p> : error ? <div role="alert" className="py-16 text-center"><Newspaper className="mx-auto mb-3 text-slate-300" size={40} /><p className="text-sm font-semibold text-slate-700">{error}</p><p className="mt-2 text-xs text-slate-500">You can also visit <a className="text-emerald-700 underline" href="https://agriculture.economictimes.indiatimes.com/" target="_blank" rel="noopener noreferrer">ET Agriculture</a> directly.</p></div> : filteredArticles.length ? <div className="mt-8 grid gap-5 md:grid-cols-2 lg:grid-cols-3">{filteredArticles.map(article => <a key={article.url} href={article.url} target="_blank" rel="noopener noreferrer" className="group flex h-full flex-col rounded-2xl border border-slate-200 bg-white p-6 transition hover:-translate-y-1 hover:border-emerald-200 hover:shadow-xl focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-emerald-100"><div className="mb-5 flex items-center justify-between gap-2"><span className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-50 px-2.5 py-1.5 text-xs font-semibold text-emerald-700"><Leaf size={13} /> ET Agriculture</span>{formatDate(article.date) && <span className="inline-flex items-center gap-1 text-xs text-slate-500"><CalendarDays size={13} />{formatDate(article.date)}</span>}</div><h3 className="text-base font-bold leading-snug text-slate-900 group-hover:text-emerald-700">{article.title}</h3><span className="mt-auto inline-flex items-center gap-1.5 pt-5 text-sm font-semibold text-emerald-700">Read at source <ExternalLink size={14} /></span></a>)}</div> : <p className="py-16 text-center text-sm text-slate-500">{query ? 'No loaded headlines match your search. Try another word or topic.' : 'No headlines are available for this topic right now.'}</p>}
        <p className="mt-8 border-t border-slate-100 pt-4 text-xs leading-relaxed text-slate-500">Headlines come from <a href="https://agriculture.economictimes.indiatimes.com/rss" target="_blank" rel="noopener noreferrer" className="text-emerald-700 underline">ET Agriculture RSS feeds</a>. Search filters headlines currently loaded in the selected topic. Confirm scheme and market details with official sources before acting.</p>
      </div>
    </main>
  </div>;
}
