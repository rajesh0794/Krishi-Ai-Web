import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Camera, FlaskConical, Loader2, ArrowRight } from 'lucide-react';
import CropPageHero from '../crop/CropPageHero';

const FIELDS = [
  ['nitrogen', 'Nitrogen', 'kg/ha'], ['phosphorus', 'Phosphorus', 'kg/ha'],
  ['potassium', 'Potassium', 'kg/ha'], ['ph', 'Soil pH', '0–14'],
  ['ec', 'Electrical conductivity', 'dS/m'], ['organic_carbon', 'Organic carbon', '%'],
  ['moisture', 'Measured soil moisture', '%'],
];
const HISTORY_KEY = 'krishi-soil-quality-history-v1';
const inputClass = 'mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100';

export default function SoilQuality() {
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState('');
  const [observation, setObservation] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [measurements, setMeasurements] = useState({});
  const [site, setSite] = useState('');
  const [history, setHistory] = useState(() => { try { const entries = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]'); return Array.isArray(entries) ? entries.slice(0, 20) : []; } catch { return []; } });
  const [notice, setNotice] = useState('');

  useEffect(() => {
    if (!file) { setPreview(''); return undefined; }
    const url = URL.createObjectURL(file); setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  const scan = async event => {
    event.preventDefault();
    if (!file || loading) return;
    setLoading(true); setObservation(''); setError('');
    try {
      const data = new FormData(); data.append('image', file);
      const base = (import.meta.env.VITE_CROP_API_URL || '').replace(/\/$/, '');
      const response = await fetch(`${base}/api/soil-quality/observe`, { method: 'POST', body: data });
      const body = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(typeof body.detail === 'string' ? body.detail : 'Could not analyze this image.');
      setObservation(body.observation);
    } catch (err) { setError(err instanceof TypeError ? 'Could not reach the API. Check that the Python server is running.' : err.message); }
    finally { setLoading(false); }
  };

  const valid = () => FIELDS.every(([key]) => {
    const value = measurements[key];
    if (value == null || value === '') return true;
    const number = Number(value);
    return Number.isFinite(number) && number >= 0 && (key !== 'ph' || number <= 14) && (!['moisture', 'organic_carbon'].includes(key) || number <= 100);
  });
  const save = () => {
    if (!valid()) { setNotice('Check the values: pH must be between 0 and 14, percentages between 0 and 100, and other values non-negative.'); return; }
    if (!FIELDS.some(([key]) => measurements[key] !== undefined && measurements[key] !== '')) { setNotice('Enter at least one measured value first.'); return; }
    const entries = [{ site: site.trim() || 'Unnamed sample', date: new Date().toISOString(), values: { ...measurements } }, ...history].slice(0, 20);
    try { localStorage.setItem(HISTORY_KEY, JSON.stringify(entries)); setHistory(entries); setNotice('Sample saved in this browser.'); }
    catch { setNotice('Could not save the sample in this browser.'); }
  };
  const remove = index => {
    const entries = history.filter((_, i) => i !== index);
    try { localStorage.setItem(HISTORY_KEY, JSON.stringify(entries)); setHistory(entries); setNotice('Sample removed.'); }
    catch { setNotice('Could not update saved samples in this browser.'); }
  };
  const exportReport = () => {
    if (!valid()) { setNotice('Correct invalid measurements before downloading.'); return; }
    const blob = new Blob([JSON.stringify({ site, measurements, units: Object.fromEntries(FIELDS.map(([key, , unit]) => [key, unit])), visual_observation: observation || null, note: 'User-entered measurements and AI visual observations; not a field-specific diagnosis or fertilizer prescription.' }, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob); const link = document.createElement('a'); link.href = url; link.download = 'soil-assessment.json'; link.click(); setTimeout(() => URL.revokeObjectURL(url), 1000);
  };
  const ph = measurements.ph !== undefined && measurements.ph !== '' && valid() ? Number(measurements.ph) : null;

  return <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20">
    <CropPageHero label="Soil quality intelligence" title="Understand your soil and land." description="Combine a soil photo with laboratory measurements and mapped sample locations." backTo="/soil" backLabel="Back to Soil Hub" />
    <main className="relative z-10 mx-auto -mt-7 max-w-6xl space-y-6 px-4 pb-20 sm:px-6">
      <div className="grid gap-6 lg:grid-cols-2">
        <form onSubmit={scan} className="rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-8">
          <div className="flex items-center gap-3"><span className="rounded-xl bg-emerald-100 p-3 text-emerald-700"><Camera size={22} /></span><div><h2 className="text-xl font-extrabold text-slate-900">AI soil scanner</h2><p className="text-sm text-slate-500">Observe visible surface features from a photo.</p></div></div>
          <label className="mt-5 flex cursor-pointer flex-col items-center rounded-2xl border-2 border-dashed border-emerald-200 bg-emerald-50/40 p-6 text-center">{preview ? <img src={preview} alt="Soil preview" className="max-h-56 rounded-xl object-contain" /> : <><Camera className="text-emerald-700" size={28} /><span className="mt-2 font-bold text-slate-700">Choose or capture a soil photo</span><span className="mt-1 text-xs text-slate-500">JPG, PNG or WEBP, up to 10 MB</span></>}<input className="sr-only" type="file" accept="image/jpeg,image/png,image/webp" onChange={event => { setFile(event.target.files?.[0] || null); setObservation(''); setError(''); }} /></label>
          <button disabled={!file || loading} className="mt-5 flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 px-5 py-3.5 text-sm font-bold text-white hover:bg-emerald-800 disabled:opacity-50">{loading ? <><Loader2 className="animate-spin" size={18} />Analyzing…</> : 'Analyze soil photo'}</button>
          {error && <p role="alert" className="mt-4 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
          {observation && <div aria-live="polite" className="mt-5 rounded-xl bg-emerald-50 p-4 text-sm leading-relaxed text-slate-700"><h3 className="mb-2 font-bold text-emerald-900">Visual observations</h3><p className="whitespace-pre-wrap">{observation}</p></div>}
          <p className="mt-4 text-xs leading-relaxed text-slate-500">Photos cannot establish soil chemistry, fertility or a definitive soil classification. Confirm possible soil types with field and laboratory tests.</p>
        </form>
        <section className="rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-8">
          <div className="flex items-center gap-3"><span className="rounded-xl bg-amber-100 p-3 text-amber-700"><FlaskConical size={22} /></span><div><h2 className="text-xl font-extrabold text-slate-900">Measured soil values</h2><p className="text-sm text-slate-500">Enter values from a soil test or sensor.</p></div></div>
          <label className="mt-5 block text-xs font-bold text-slate-600">Field or sample name<input className={inputClass} maxLength={100} value={site} onChange={e => setSite(e.target.value)} placeholder="Optional" /></label>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">{FIELDS.map(([key, label, unit]) => <label key={key} className="text-xs font-bold text-slate-600">{label} <span className="font-normal text-slate-400">({unit})</span><input type="number" min="0" max={key === 'ph' ? 14 : ['organic_carbon', 'moisture'].includes(key) ? 100 : undefined} step="any" className={inputClass} value={measurements[key] ?? ''} onChange={e => { setMeasurements(prev => ({ ...prev, [key]: e.target.value })); setNotice(''); }} /></label>)}</div>
          {ph !== null && <p className="mt-4 rounded-xl bg-slate-50 p-3 text-sm text-slate-700">Entered pH: <strong>{ph}</strong> ({ph < 7 ? 'acidic' : ph > 7 ? 'alkaline' : 'neutral'}). Crop suitability depends on more than pH.</p>}
          <p className="mt-4 text-xs leading-relaxed text-slate-500">Use only values in the displayed units. Interpretation depends on the test method, crop and location; this page does not calculate a fertility score or prescribe a fertilizer.</p>
          <div className="mt-5 flex flex-wrap gap-3"><button type="button" onClick={save} className="rounded-xl bg-emerald-700 px-4 py-3 text-sm font-bold text-white hover:bg-emerald-800">Save sample locally</button><button type="button" onClick={exportReport} className="rounded-xl border border-slate-200 px-4 py-3 text-sm font-bold text-slate-700">Download report</button></div>{notice && <p role="status" className="mt-3 text-sm text-slate-600">{notice}</p>}
        </section>
      </div>
      {history.length > 0 && <section className="rounded-3xl border border-slate-200 bg-white p-6 sm:p-8"><h2 className="text-xl font-extrabold text-slate-900">Saved soil history</h2><p className="mt-2 text-sm text-slate-500">Saved only in this browser; compare measurements taken using compatible methods and units.</p><div className="mt-4 space-y-3">{history.map((entry, index) => <div key={`${entry.date}-${index}`} className="rounded-xl border border-slate-100 p-4"><div className="flex flex-wrap justify-between gap-3"><p className="font-bold text-slate-800">{entry.site} <span className="ml-2 text-xs font-normal text-slate-500">{new Date(entry.date).toLocaleString()}</span></p><button type="button" onClick={() => remove(index)} className="text-xs font-semibold text-red-700 hover:underline">Remove</button></div><p className="mt-2 text-sm leading-relaxed text-slate-600">{FIELDS.filter(([key]) => entry.values?.[key] !== undefined && entry.values[key] !== '').map(([key, label, unit]) => `${label}: ${entry.values[key]} ${unit === '0–14' ? '' : unit}`).join(' · ')}</p></div>)}</div></section>}
      <section className="overflow-hidden rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-8">
        <p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Soil profile</p>
        <h2 className="mt-2 text-2xl font-extrabold text-slate-900">Explore soil layers in 3D</h2>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-slate-600">A simple illustration of soil layers, from the surface to the material below.</p>
        <div className="mt-8 grid items-center gap-8 md:grid-cols-2">
          <div className="flex min-h-[240px] items-center justify-center overflow-hidden rounded-2xl bg-gradient-to-br from-emerald-50 to-amber-50 p-10" aria-label="Illustrative three-dimensional soil block">
            <div className="w-56" style={{ transform: 'rotateX(55deg) rotateZ(-35deg)', transformStyle: 'preserve-3d' }}>
              <div className="h-36 rounded-t-lg border border-emerald-800/20 bg-gradient-to-br from-emerald-500 to-emerald-800 shadow-xl" />
              <div className="h-7 border-x border-amber-950/20 bg-[#6b422a]" />
              <div className="h-9 border-x border-amber-950/20 bg-[#a86d42]" />
              <div className="h-7 rounded-b-lg border border-amber-950/20 bg-[#d3b68b]" />
            </div>
          </div>
          <div className="space-y-4 text-sm leading-relaxed text-slate-600">
            {[['bg-emerald-700', 'Surface', 'Plant cover and the soil surface.'], ['bg-[#6b422a]', 'Topsoil', 'The upper mineral layer, often containing organic material.'], ['bg-[#a86d42]', 'Subsoil', 'The layer beneath the topsoil.'], ['bg-[#d3b68b]', 'Parent material', 'Material beneath the developed soil layers.']].map(([color, label, description]) => <div key={label} className="flex gap-3"><span className={`mt-1 h-3 w-3 shrink-0 rounded-full ${color}`} /><p><strong className="text-slate-900">{label}:</strong> {description}</p></div>)}
          </div>
        </div>
        <p className="mt-5 rounded-xl bg-amber-50 p-4 text-xs leading-relaxed text-amber-900">Illustration only. Layer depth, color and composition are not measurements of your land.</p>
      </section>
      <section className="rounded-3xl border border-slate-200 bg-white p-6 sm:p-8"><h2 className="text-xl font-extrabold text-slate-900">Explore related tools</h2><div className="mt-4 grid gap-3 sm:grid-cols-3">{[['/crop_recommendation', 'Crop suggestions'], ['/soil/fertilizer', 'Fertilizer scanner'], ['/farm-twin', 'Digital Farm Twin']].map(([path, title]) => <Link key={path} to={path} className="flex items-center justify-between rounded-xl border border-emerald-100 bg-emerald-50 p-4 text-sm font-bold text-emerald-800 hover:bg-emerald-100">{title}<ArrowRight size={16} /></Link>)}</div><p className="mt-4 text-xs leading-relaxed text-slate-500">These tools require their own inputs. Soil health card OCR, soil quality zones, 3D fertility mapping and field-specific fertilizer prescriptions are not available here yet.</p></section>
    </main>
  </div>;
}
