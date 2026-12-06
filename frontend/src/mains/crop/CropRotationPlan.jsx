import React, { useState } from 'react';
import { ArrowRight, Sprout } from 'lucide-react';
import CropPageHero from './CropPageHero';

const CROPS = ['Rice', 'Wheat', 'Cotton', 'Maize', 'Groundnut', 'Soybean'];

export default function CropRotationPlan() {
  const [previousCrop, setPreviousCrop] = useState('');
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const generate = async (event) => {
    event.preventDefault();
    if (!previousCrop || loading) return;
    setLoading(true);
    setError('');
    setReport(null);
    try {
      const base = (import.meta.env.VITE_CROP_API_URL || '').replace(/\/$/, '');
      const response = await fetch(`${base}/api/croprotationplan/generate`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ previous_crop: previousCrop }),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(typeof data.detail === 'string' ? data.detail : 'Could not generate a rotation plan.');
      setReport(data);
    } catch (err) {
      setError(err instanceof TypeError ? 'Could not reach the API. Check that the Python server is running.' : err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20">
      <CropPageHero label="Crop rotation" title="Explore a crop rotation." description="Choose your previous crop to see a three-year example for discussion with a local expert." />
      <main className="relative z-10 mx-auto -mt-7 max-w-5xl px-4 pb-20 sm:px-6">
        <form onSubmit={generate} className="rounded-3xl border border-emerald-900/10 bg-white p-6 shadow-xl sm:p-10">
          <h2 className="text-2xl font-extrabold text-slate-900">Your previous crop</h2>
          <p className="mt-2 text-sm leading-relaxed text-slate-600">Choose from the crops with a rotation example. This tool does not yet tailor plans to soil or local conditions.</p>
          <label htmlFor="rotation-crop" className="mt-6 block text-xs font-bold uppercase tracking-wider text-slate-600">Previous or current crop</label>
          <select id="rotation-crop" required value={previousCrop} onChange={(event) => { setPreviousCrop(event.target.value); setReport(null); setError(''); }} className="mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-slate-800 focus:border-emerald-500 focus:outline-none focus:ring-4 focus:ring-emerald-100">
            <option value="">Select a crop</option>
            {CROPS.map(crop => <option key={crop} value={crop}>{crop}</option>)}
          </select>
          <button disabled={loading || !previousCrop} className="mt-6 flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 px-5 py-4 font-bold text-white hover:bg-emerald-800 disabled:opacity-50">
            {loading ? 'Generating example…' : 'Show rotation example'} <ArrowRight size={18} />
          </button>
          {error && <p role="alert" className="mt-4 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
        </form>
        {report && <section className="mt-8 rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-10" aria-live="polite">
          <p className="text-xs font-bold uppercase tracking-widest text-emerald-700">{report.method}</p>
          <h2 className="mt-2 text-2xl font-extrabold text-slate-900">Example after {report.previous_crop}</h2>
          <div className="mt-6 grid gap-4 sm:grid-cols-3">
            {report.year_plans.map(year => <div key={year.year} className="rounded-2xl border border-emerald-100 bg-emerald-50 p-5"><Sprout className="text-emerald-700" size={22} /><p className="mt-3 text-xs font-bold uppercase tracking-wider text-emerald-700">Year {year.year}</p><p className="mt-1 text-xl font-bold text-slate-900">{year.crop}</p></div>)}
          </div>
          <p className="mt-6 rounded-xl bg-amber-50 p-4 text-sm leading-relaxed text-amber-900">{report.limitations}</p>
        </section>}
      </main>
    </div>
  );
}
