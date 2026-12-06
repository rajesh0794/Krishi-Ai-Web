import { useEffect, useState } from 'react';
import { ArrowLeft, ArrowRight, ExternalLink, Leaf, MapPin, RefreshCw, Search, Sprout } from 'lucide-react';
import CropImages from './CropImages';

const API_BASE = (import.meta.env.VITE_CROP_API_URL || '').replace(/\/$/, '');
const PAGE_SIZE = 100;
const additionalCrops = [
  'Wheat', 'Rice', 'Cotton', 'Sesamum', 'Safflower', 'Soyabean', 'Sugarcane',
  'Sunflower', 'Mustard', 'Tomato', 'Onion', 'Potato', 'Brinjal', 'Cabbage',
  'Cauliflower', 'Carrot', 'Cucumber', 'Green Chilli', 'Ginger', 'Garlic',
  'Turmeric', 'Coriander', 'Cumin', 'Black Pepper', 'Banana', 'Mango',
  'Apple', 'Grapes', 'Orange', 'Papaya', 'Pomegranate', 'Coconut', 'Arecanut',
];
// Twemoji SVGs provide lightweight illustrations for crops without local photos.
const cropEmoji = {
  Wheat: '🌾', Rice: '🌾', Cotton: '🌿', Sesamum: '🌱', Safflower: '🌼',
  Soyabean: '🫘', Sugarcane: '🌿', Sunflower: '🌻', Mustard: '🌱', Tomato: '🍅',
  Onion: '🧅', Potato: '🥔', Brinjal: '🍆', Cabbage: '🥬', Cauliflower: '🥦',
  Carrot: '🥕', Cucumber: '🥒', 'Green Chilli': '🌶', Ginger: '🫚', Garlic: '🧄',
  Turmeric: '🌱', Coriander: '🌿', Cumin: '🌱', 'Black Pepper': '🌿', Banana: '🍌',
  Mango: '🥭', Apple: '🍎', Grapes: '🍇', Orange: '🍊', Papaya: '🍈',
  Pomegranate: '🍎', Coconut: '🥥', Arecanut: '🌴',
};
const emojiSvg = (symbol) => `https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/${Array.from(symbol).map((char) => char.codePointAt(0).toString(16)).filter((code) => code !== 'fe0f').join('-')}.svg`;
const cropShortcuts = [
  ...CropImages.map(({ crop_name, crop_image }) => ({ name: crop_name, image: crop_image })),
  ...additionalCrops.map((name) => ({ name, image: emojiSvg(cropEmoji[name]) })),
].sort((a, b) => a.name.localeCompare(b.name));

function CropImage({ image }) {
  const [failed, setFailed] = useState(false);
  return failed ? (
    <span className="grid h-11 w-11 place-items-center rounded-full bg-emerald-100 text-emerald-700"><Sprout size={22} aria-hidden="true" /></span>
  ) : (
    <img src={image} alt="" loading="lazy" onError={() => setFailed(true)} className="h-11 w-11 rounded-full object-cover" />
  );
}
const price = (value) => {
  const number = Number(value);
  return value !== null && value !== undefined && value !== '' && Number.isFinite(number)
    ? `₹${number.toLocaleString('en-IN')}` : '—';
};

export default function Prices() {
  const [commodity, setCommodity] = useState('');
  const [state, setState] = useState('');
  const [filters, setFilters] = useState({ commodity: '', state: '' });
  const [offset, setOffset] = useState(0);
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);
  const [showAllCrops, setShowAllCrops] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    const params = new URLSearchParams({ offset: String(offset), limit: String(PAGE_SIZE) });
    if (filters.commodity) params.set('commodity', filters.commodity);
    if (filters.state) params.set('state', filters.state);
    setLoading(true);
    setError('');
    setResult(null);
    fetch(`${API_BASE}/api/prices/mandi?${params}`, { signal: controller.signal })
      .then(async (response) => {
        const data = await response.json();
        if (!response.ok) throw new Error(data.detail || 'Could not load market prices.');
        return data;
      })
      .then(setResult)
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message || 'Could not connect to the price service.'); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [filters, offset, refresh]);

  const applyFilters = (event) => {
    event.preventDefault();
    setOffset(0);
    setFilters({ commodity: commodity.trim(), state: state.trim() });
  };
  const selectCrop = (name) => {
    setCommodity(name);
    setOffset(0);
    setFilters({ commodity: name, state: state.trim() });
  };
  const records = result?.records || [];
  const hasNext = result && (Number.isFinite(Number(result.total)) && result.total !== null
    ? offset + records.length < Number(result.total) : records.length === PAGE_SIZE);

  return (
    <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20">
      <section className="bg-[#e8f1e8] px-4 pb-16 pt-12 sm:px-6 sm:pb-20 sm:pt-16">
        <div className="mx-auto flex max-w-7xl flex-col justify-between gap-8 md:flex-row md:items-end">
          <div className="max-w-2xl">
            <p className="mb-4 text-xs font-bold uppercase tracking-[0.18em] text-emerald-700">Market information</p>
            <h1 className="text-4xl font-extrabold leading-[1.08] tracking-tight text-emerald-950 sm:text-5xl lg:text-6xl">Crop prices, closer to your field.</h1>
            <p className="mt-5 max-w-xl text-base leading-relaxed text-emerald-900/70 sm:text-lg">Explore reported wholesale prices by crop, state and market.</p>
          </div>
          <div className="flex max-w-xs items-center gap-4 rounded-2xl border border-emerald-900/10 bg-white/65 p-4">
            <span className="grid h-12 w-12 shrink-0 place-items-center rounded-xl bg-emerald-800 text-lime-200"><Sprout size={24} /></span>
            <p className="text-sm leading-relaxed text-emerald-900/75">Prices are reported by market and date. They are not live quotes.</p>
          </div>
        </div>
      </section>
      <main className="relative z-10 mx-auto -mt-7 max-w-7xl space-y-8 px-4 pb-16 sm:px-6">
        <section className="rounded-3xl border border-emerald-900/10 bg-white p-6 shadow-xl shadow-emerald-950/5 sm:p-8">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div><p className="text-xs font-bold uppercase tracking-[0.15em] text-emerald-700">Find a market</p><h2 className="mt-2 text-2xl font-bold text-slate-900">Browse crop prices</h2><p className="mt-2 text-sm text-slate-500">Filter using the exact commodity or state name reported by the source.</p></div>
            <button type="button" onClick={() => setRefresh((n) => n + 1)} disabled={loading} className="inline-flex items-center gap-2 rounded-xl border border-emerald-200 px-4 py-2.5 text-sm font-semibold text-emerald-800 hover:bg-emerald-50 disabled:opacity-50"><RefreshCw size={16} className={loading ? 'animate-spin' : ''} /> Refresh</button>
          </div>
          <form onSubmit={applyFilters} className="mt-6 grid gap-3 sm:grid-cols-[1fr_1fr_auto]">
            <label className="text-xs font-semibold text-slate-600">Crop name<input value={commodity} onChange={(e) => setCommodity(e.target.value)} placeholder="e.g. Wheat" className="mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100" /></label>
            <label className="text-xs font-semibold text-slate-600">State<input value={state} onChange={(e) => setState(e.target.value)} placeholder="e.g. Karnataka" className="mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100" /></label>
            <button type="submit" className="inline-flex items-center justify-center gap-2 self-end rounded-xl bg-emerald-800 px-6 py-3 text-sm font-bold text-white hover:bg-emerald-900"><Search size={17} /> Search</button>
          </form>
          <div className="mt-7 border-t border-slate-100 pt-6">
            <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
              <p className="text-xs font-bold uppercase tracking-[0.14em] text-slate-500">Browse crops</p>
              <button type="button" onClick={() => setShowAllCrops(!showAllCrops)} aria-expanded={showAllCrops} className="text-xs font-semibold text-emerald-700 hover:underline">{showAllCrops ? 'Show fewer' : `Show all ${cropShortcuts.length} crops`}</button>
            </div>
            <div className="grid grid-cols-3 gap-2 sm:grid-cols-5 md:grid-cols-6 lg:grid-cols-8">
              <button type="button" onClick={() => selectCrop('')} className="flex min-h-[100px] flex-col items-center justify-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 px-2 py-3 text-xs font-semibold text-emerald-800 transition hover:bg-emerald-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-emerald-600">
                <span className="grid h-11 w-11 place-items-center rounded-full bg-white text-emerald-700"><Leaf size={22} aria-hidden="true" /></span>
                All crops
              </button>
              {(showAllCrops ? cropShortcuts : cropShortcuts.slice(0, 8)).map((crop) => (
                <button key={crop.name} type="button" onClick={() => selectCrop(crop.name)} className="flex min-h-[100px] flex-col items-center justify-center gap-2 rounded-xl border border-slate-100 bg-slate-50 px-2 py-3 text-xs font-semibold capitalize text-slate-700 transition hover:border-emerald-300 hover:bg-emerald-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-emerald-600">
                  <CropImage image={crop.image} />
                  <span className="text-center">{crop.name}</span>
                </button>
              ))}
            </div>
            <p className="mt-3 text-xs text-slate-500">Looking for another crop? Enter its commodity name in the search above. Some illustrations are from <a className="text-emerald-700 underline" href="https://github.com/twitter/twemoji" target="_blank" rel="noreferrer">Twemoji</a> (CC BY 4.0).</p>
          </div>
        </section>
        <section className="overflow-hidden rounded-3xl border border-emerald-900/10 bg-white shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 px-6 py-5"><div><h2 className="flex items-center gap-2 text-lg font-bold text-slate-900"><Leaf size={19} className="text-emerald-700" /> Reported mandi prices</h2><p className="mt-1 text-xs text-slate-500">Wholesale prices in ₹ per quintal; dates and markets may differ.</p></div><a href="https://data.gov.in/resource/current-daily-price-various-commodities-various-markets-mandi" target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-700 hover:underline">Source: data.gov.in <ExternalLink size={13} /></a></div>
          {loading ? <p role="status" className="px-6 py-12 text-center text-sm text-slate-500">Loading market prices…</p> : error ? <div role="alert" className="px-6 py-12 text-center"><p className="font-semibold text-slate-800">Market prices are unavailable</p><p className="mx-auto mt-2 max-w-lg text-sm leading-relaxed text-slate-500">{error}</p></div> : records.length === 0 ? <p className="px-6 py-12 text-center text-sm text-slate-500">No records found. Try another crop or state name.</p> : <div className="overflow-x-auto"><table className="w-full min-w-[760px] text-left text-sm"><thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500"><tr><th className="px-6 py-4">Crop / variety</th><th className="px-6 py-4">Market</th><th className="px-6 py-4">Reported date</th><th className="px-6 py-4">Modal price</th><th className="px-6 py-4">Min – max</th></tr></thead><tbody className="divide-y divide-slate-100">{records.map((item, index) => <tr key={`${offset}-${index}`} className="hover:bg-emerald-50/40"><td className="px-6 py-4"><span className="font-semibold text-slate-900">{item.commodity || '—'}</span><span className="mt-1 block text-xs text-slate-500">{item.variety || '—'}</span></td><td className="px-6 py-4 text-slate-600"><span className="inline-flex items-center gap-1"><MapPin size={14} className="text-emerald-600" />{item.market || '—'}</span><span className="mt-1 block text-xs text-slate-500">{[item.district, item.state].filter(Boolean).join(', ')}</span></td><td className="px-6 py-4 text-slate-600">{item.arrival_date || '—'}</td><td className="px-6 py-4 font-bold text-emerald-800">{price(item.modal_price)}</td><td className="px-6 py-4 text-slate-600">{price(item.min_price)} – {price(item.max_price)}</td></tr>)}</tbody></table></div>}
          {result && records.length > 0 && <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 px-6 py-4 text-sm text-slate-500"><span>Showing {offset + 1}–{offset + records.length}{result.total != null ? ` of ${Number(result.total).toLocaleString('en-IN')}` : ''}</span><div className="flex gap-2"><button type="button" disabled={offset === 0} onClick={() => setOffset(Math.max(0, offset - PAGE_SIZE))} className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold disabled:opacity-40"><ArrowLeft size={14} /> Previous</button><button type="button" disabled={!hasNext} onClick={() => setOffset(offset + PAGE_SIZE)} className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold disabled:opacity-40">Next <ArrowRight size={14} /></button></div></div>}
        </section>
      </main>
    </div>
  );
}
