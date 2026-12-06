import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Camera, ScanLine, Sprout, Calculator, ArrowRight, Loader2 } from 'lucide-react';
import CropPageHero from '../crop/CropPageHero';
import NutrientMap from './NutrientMap';

const FIELDS = [
  ['name', 'Fertilizer name'], ['category', 'Category'], ['npk', 'NPK composition'],
  ['manufacturer', 'Manufacturer'], ['expiry', 'Expiry date'], ['label_instructions', 'Instructions visible on label'],
];
const GUIDANCE = [
  ['suitable_crops', 'Suitable crops'], ['soil_conditions', 'Soil considerations'], ['benefits', 'Potential benefits'],
  ['application_methods', 'Application methods'], ['safety', 'Safety precautions'], ['overuse_risks', 'Risks of overuse'], ['uncertainties', 'Uncertainties'],
];
const inputStyle = 'mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100';

export default function SoilFertilizerRecommendation() {
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState('');
  const [crop, setCrop] = useState('');
  const [soil, setSoil] = useState('');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [area, setArea] = useState('');
  const [areaUnit, setAreaUnit] = useState('acre');
  const [rate, setRate] = useState('');
  const [rateUnit, setRateUnit] = useState('acre');

  useEffect(() => {
    if (!file) { setPreview(''); return undefined; }
    const url = URL.createObjectURL(file);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  const scan = async (event) => {
    event.preventDefault();
    if (!file || loading) return;
    setLoading(true); setError(''); setResult(null);
    try {
      const form = new FormData();
      form.append('image', file); form.append('crop', crop); form.append('soil', soil);
      const base = (import.meta.env.VITE_CROP_API_URL || '').replace(/\/$/, '');
      const response = await fetch(`${base}/api/fertilizer-recommendation/scan`, { method: 'POST', body: form });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(typeof data.detail === 'string' ? data.detail : 'Could not scan the label.');
      setResult(data);
    } catch (err) {
      setError(err instanceof TypeError ? 'Could not reach the API. Check that the Python server is running.' : err.message);
    } finally { setLoading(false); }
  };

  const numericArea = Number(area), numericRate = Number(rate);
  const areaInAcres = areaUnit === 'hectare' ? numericArea * 2.4710538147 : numericArea;
  const convertedArea = rateUnit === 'hectare' ? areaInAcres / 2.4710538147 : areaInAcres;
  const quantity = area !== '' && rate !== '' && numericArea > 0 && numericRate >= 0 && Number.isFinite(convertedArea * numericRate) ? convertedArea * numericRate : null;

  return <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20">
    <CropPageHero label="Fertilizer intelligence" title="Understand your fertilizer." description="Scan a bag label, review its composition and explore guidance for your crop and land." backTo="/soil" backLabel="Back to Soil Hub" />
    <main className="relative z-10 mx-auto -mt-7 max-w-6xl space-y-6 px-4 pb-20 sm:px-6">
      <div className="grid gap-6 lg:grid-cols-[1.1fr_0.9fr]">
        <form onSubmit={scan} className="rounded-3xl border border-slate-200 bg-white p-6 shadow-xl shadow-emerald-950/5 sm:p-8">
          <div className="flex items-center gap-3"><div className="rounded-xl bg-emerald-100 p-3 text-emerald-700"><ScanLine size={22} /></div><div><h2 className="text-xl font-extrabold text-slate-900">Scan fertilizer</h2><p className="text-sm text-slate-500">Upload a clear photo of the product label.</p></div></div>
          <label className="mt-6 flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-emerald-200 bg-emerald-50/40 p-6 text-center hover:bg-emerald-50">
            {preview ? <img src={preview} alt="Fertilizer label preview" className="max-h-60 rounded-xl object-contain" /> : <><Camera size={30} className="text-emerald-700" /><span className="mt-3 font-bold text-slate-700">Choose an image or use your camera</span><span className="mt-1 text-xs text-slate-500">JPG, PNG or WEBP, up to 10 MB</span></>}
            <input type="file" accept="image/jpeg,image/png,image/webp" className="sr-only" onChange={event => { setFile(event.target.files?.[0] || null); setResult(null); setError(''); }} />
          </label>
          {file && <p className="mt-2 break-all text-xs text-slate-500">{file.name} · Select the image to change it</p>}
          <div className="mt-5 grid gap-4 sm:grid-cols-2"><label className="text-xs font-bold text-slate-600">Crop (optional)<input className={inputStyle} value={crop} maxLength={100} onChange={e => setCrop(e.target.value)} placeholder="e.g. tomato" /></label><label className="text-xs font-bold text-slate-600">Soil type (optional)<input className={inputStyle} value={soil} maxLength={100} onChange={e => setSoil(e.target.value)} placeholder="e.g. loamy" /></label></div>
          <button disabled={!file || loading} className="mt-6 flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 px-5 py-4 text-sm font-bold text-white hover:bg-emerald-800 disabled:opacity-50">{loading ? <><Loader2 className="animate-spin" size={18} /> Reading label…</> : <><ScanLine size={18} /> Identify fertilizer</>}</button>
          {error && <p role="alert" className="mt-4 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
        </form>
        <section className="rounded-3xl border border-slate-200 bg-white p-6 shadow-xl shadow-emerald-950/5 sm:p-8">
          <div className="flex items-center gap-3"><div className="rounded-xl bg-amber-100 p-3 text-amber-700"><Calculator size={22} /></div><div><h2 className="text-xl font-extrabold text-slate-900">Land quantity calculator</h2><p className="text-sm text-slate-500">Scale an existing product application rate to your land.</p></div></div>
          <div className="mt-6 grid grid-cols-2 gap-4"><label className="text-xs font-bold text-slate-600">Land area<input type="number" min="0" step="any" className={inputStyle} value={area} onChange={e => setArea(e.target.value)} placeholder="e.g. 2" /></label><label className="text-xs font-bold text-slate-600">Area unit<select className={inputStyle} value={areaUnit} onChange={e => setAreaUnit(e.target.value)}><option value="acre">Acres</option><option value="hectare">Hectares</option></select></label><label className="text-xs font-bold text-slate-600">Known product rate (kg)<input type="number" min="0" step="any" className={inputStyle} value={rate} onChange={e => setRate(e.target.value)} placeholder="From label or adviser" /></label><label className="text-xs font-bold text-slate-600">Rate per<select className={inputStyle} value={rateUnit} onChange={e => setRateUnit(e.target.value)}><option value="acre">Acre</option><option value="hectare">Hectare</option></select></label></div>
          {quantity !== null && <div aria-live="polite" className="mt-5 rounded-xl bg-emerald-50 p-4 text-emerald-900"><p className="text-xs font-bold uppercase tracking-wide">Calculated product quantity</p><p className="mt-1 text-2xl font-extrabold">{quantity.toLocaleString(undefined, { maximumFractionDigits: 2 })} kg</p></div>}
          <p className="mt-5 text-xs leading-relaxed text-slate-500">This multiplies your supplied product rate by area; it does not recommend a rate or assess nutrient needs. Confirm the product, units and rate against the label and local soil-test advice.</p>
          <div className="mt-6 border-t border-slate-100 pt-5"><Link to="/farm-twin" className="inline-flex items-center gap-2 text-sm font-bold text-emerald-700 hover:underline"><Sprout size={16} /> Open Farm Twin <ArrowRight size={15} /></Link><p className="mt-2 text-xs text-slate-500">Enter land area manually; saved fields are not connected to this calculator.</p></div>
        </section>
      </div>
      {result && <section aria-live="polite" className="rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-8"><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Scan results</p><h2 className="mt-2 text-2xl font-extrabold text-slate-900">Label details</h2><p className="mt-2 text-sm text-slate-600">AI transcription can be incorrect. Compare each detail with the original package.</p><div className="mt-6 grid gap-4 sm:grid-cols-2">{FIELDS.map(([key, title]) => <div key={key} className="rounded-xl bg-slate-50 p-4"><h3 className="text-xs font-bold uppercase tracking-wide text-slate-500">{title}</h3><p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-800">{result[key]}</p></div>)}</div><h3 className="mt-8 text-lg font-extrabold text-slate-900">General guidance</h3><p className="mt-1 text-sm text-slate-500">AI guidance is not a field-specific recommendation.</p><div className="mt-4 grid gap-4 sm:grid-cols-2">{GUIDANCE.map(([key, title]) => <div key={key} className="rounded-xl border border-emerald-100 p-4"><h4 className="font-bold text-emerald-800">{title}</h4><p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-600">{result[key]}</p></div>)}</div><p className="mt-6 rounded-xl bg-amber-50 p-4 text-sm leading-relaxed text-amber-900">A photo cannot measure soil nutrients or establish the correct dose. Use a soil test, product label, and local crop-specific advice before applying fertilizer.</p></section>}
      <NutrientMap />
    </main>
  </div>;
}
