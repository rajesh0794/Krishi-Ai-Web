import React, { useState } from 'react';
import AdvantagesDisadvantages from '../../components/models/AdvantagesDisadvantages';
import { ArrowRight, FlaskConical, Leaf, Sprout } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { saveCropRecommendation } from '../../lib/cropHistory';

const soilFields = [
    { key: 'Nitrogen', label: 'Nitrogen', unit: 'kg/ha', placeholder: 'e.g. 90' },
    { key: 'Phosphorus', label: 'Phosphorus', unit: 'kg/ha', placeholder: 'e.g. 42' },
    { key: 'Potassium', label: 'Potassium', unit: 'kg/ha', placeholder: 'e.g. 38' },
    { key: 'Temperature', label: 'Temperature', unit: '°C', placeholder: 'e.g. 26' },
    { key: 'Humidity', label: 'Humidity', unit: '%', placeholder: 'e.g. 72' },
    { key: 'ph', label: 'Soil pH', unit: 'pH', placeholder: 'e.g. 6.5' },
    { key: 'Rainfall', label: 'Rainfall', unit: 'mm', placeholder: 'e.g. 180' },
];

const items = [
    { type: 'advantage', text: 'Helps farmers make data-driven decisions.' },
    { type: 'disadvantage', text: 'Requires accurate and up-to-date data for best results.' },
    { type: 'advantage', text: 'Suggests crops for further evaluation based on supplied conditions.' },
    { type: 'disadvantage', text: 'May involve initial costs for data collection and analysis tools.' },
    { type: 'disadvantage', text: 'Does not predict crop failure or account for all local conditions.' },
    { type: 'disadvantage', text: 'Dependent on technology, which can be a barrier for some farmers.' },
    { type: 'disadvantage', text: 'Requires local guidance on irrigation and fertilizer use.' },
    { type: 'disadvantage', text: 'May need ongoing support and updates to stay effective.' },
];

const ReportCard = ({ report }) => (
    <div className="mt-8 overflow-hidden rounded-3xl border border-slate-200 bg-white shadow-xl">
        <div className="bg-emerald-700 px-6 py-9 text-center text-white">
            <p className="text-xs font-bold uppercase tracking-widest text-emerald-100">Suggested crop</p>
            <h2 className="mt-2 text-4xl font-extrabold">{report.crop}</h2>
            {report.confidence != null && <p className="mt-3 text-sm text-emerald-50">Model score: {report.confidence.toFixed(1)}%</p>}
        </div>
        <div className="space-y-5 p-6 sm:p-8">
            <p className="text-sm leading-relaxed text-slate-700">This is a model suggestion based on the values entered. Its score is not a measured chance of success or accuracy for your field.</p>
            {report.alternatives.length > 0 && <div><h3 className="font-bold text-slate-900">Other model suggestions</h3><p className="mt-2 text-sm text-slate-600">{report.alternatives.map(a => `${a.crop} (${a.confidence.toFixed(1)}% model score)`).join(' · ')}</p></div>}
            <p className="rounded-xl bg-amber-50 p-4 text-sm leading-relaxed text-amber-900">Check the crop, season, water availability, soil test units and local conditions with a local agricultural expert before planting. The model does not estimate yield, prices, fertilizer rates or crop failure risk.</p>
        </div>
    </div>
);

/* ======================================================================
   MAIN COMPONENT
   ====================================================================== */

const CropRecommendation = () => {
    const { currentUser } = useAuth();
    const [isLoading, setIsloading] = useState(false);
    const [error, setError] = useState(null);
    const [formData, setFormData] = useState({ category: 'field_crops', Nitrogen: '', Phosphorus: '', Potassium: '', Temperature: '', Humidity: '', ph: '', Rainfall: '' });
    const [report, setReport] = useState(null);
    const [historyNotice, setHistoryNotice] = useState('');

    // No initial spinner needed — Spinner.jsx is a full-screen preloader

    const handleChange = (e) => {
        setFormData({ ...formData, [e.target.name]: e.target.value });
    };

    const handlePredictClick = async (e) => {
        e.preventDefault();
        setError(null);
        setIsloading(true);
        setReport(null);
        setHistoryNotice('');

        try {
            const base = (import.meta.env.VITE_CROP_API_URL || '').replace(/\/$/, '');
            const url = `${base}/api/croprecommendation/predict`;

            const N  = parseFloat(formData.Nitrogen);
            const P  = parseFloat(formData.Phosphorus);
            const K  = parseFloat(formData.Potassium);
            const T  = parseFloat(formData.Temperature);
            const H  = parseFloat(formData.Humidity);
            const ph = parseFloat(formData.ph);
            const R  = parseFloat(formData.Rainfall);

            // Validate all fields are numbers and within API schema bounds
            if ([N, P, K, T, H, ph, R].some(isNaN)) {
                setError('Please fill in all soil parameters before submitting.');
                setIsloading(false);
                return;
            }
            if ([N, P, K, R].some(value => value < 0)) { setError('Nutrient values and rainfall cannot be negative.'); setIsloading(false); return; }
            if (T < -50 || T > 60)  { setError('Temperature must be between -50 and 60 °C.'); setIsloading(false); return; }
            if (H < 0  || H > 100)  { setError('Humidity must be between 0 and 100 %.'); setIsloading(false); return; }
            if (ph < 0 || ph > 14)  { setError('Soil pH must be between 0 and 14.'); setIsloading(false); return; }

            const payload = {
                category: formData.category,
                Nitrogen: N,
                Phosphorus: P,
                Potassium: K,
                Temperature: T,
                Humidity: H,
                ph: ph,
                Rainfall: R,
            };

            const res = await fetch(url, {
                headers: { 'Content-Type': 'application/json' },
                method: 'POST',
                body: JSON.stringify(payload),
            });
            const data = await res.json().catch(() => ({}));

            if (!res.ok) {
                throw new Error(typeof data?.detail === 'string' ? data.detail : `Prediction service returned an error (${res.status}).`);
            }

            // FastAPI returns: { Prediction, Confidence, Alternatives, AIInsight, Category, Source }
            const crop = data?.Prediction;
            if (!crop) {
                throw new Error(`Prediction not returned by server. Response keys: ${Object.keys(data || {}).join(', ')}`);
            }

            const confidence = typeof data?.Confidence === 'number' ? data.Confidence : null;
            const alternatives = Array.isArray(data?.Alternatives) ? data.Alternatives : [];
            setReport({ crop, confidence, alternatives });

            if (currentUser) {
                try {
                    await saveCropRecommendation(currentUser.uid, crop, payload, confidence);
                    setHistoryNotice('Recommendation saved to your account.');
                } catch {
                    setHistoryNotice('The recommendation could not be saved to your account.');
                }
            }
        } catch (err) {
            setError(err instanceof TypeError ? "Couldn't reach the prediction service. Check that the Python API is running and try again." : err.message || 'The prediction could not be completed. Please try again.');
        } finally {
            setIsloading(false);
        }
    };

    return (
        <div className="w-full min-h-screen bg-[#f7faf8] pt-16 sm:pt-20 font-sans">
                    <section className="bg-[#e8f1e8] px-4 pb-16 pt-12 sm:px-6 sm:pb-20 sm:pt-16">
                        <div className="mx-auto flex max-w-7xl flex-col justify-between gap-8 md:flex-row md:items-end">
                            <div className="max-w-2xl">
                                <p className="mb-4 text-xs font-bold uppercase tracking-[0.18em] text-emerald-700">Crop recommendation</p>
                                <h1 className="text-4xl font-extrabold leading-[1.08] tracking-tight text-emerald-950 sm:text-5xl lg:text-6xl">Find the right crop for your soil.</h1>
                                <p className="mt-5 max-w-xl text-base leading-relaxed text-emerald-900/70 sm:text-lg">Enter your soil and weather readings to explore a recommendation for your field.</p>
                            </div>
                            <div className="flex max-w-xs items-center gap-4 rounded-2xl border border-emerald-900/10 bg-white/65 p-4">
                                <span className="grid h-12 w-12 shrink-0 place-items-center rounded-xl bg-emerald-800 text-lime-200"><Sprout size={24} /></span>
                                <p className="text-sm leading-relaxed text-emerald-900/75">Start with your latest soil test and local growing conditions.</p>
                            </div>
                        </div>
                    </section>

                    <main className="relative z-10 mx-auto max-w-7xl px-4 pb-16 sm:px-6 sm:pb-20">
                        <div className="-mt-7 grid overflow-hidden rounded-3xl border border-emerald-900/10 bg-white shadow-xl shadow-emerald-950/5 lg:grid-cols-[1.4fr_0.6fr]">
                            <section className="p-5 sm:p-8 lg:p-10">
                                <div className="mb-8 flex items-start gap-4">
                                    <div className="grid h-11 w-11 shrink-0 place-items-center rounded-xl bg-emerald-50 text-emerald-700"><FlaskConical size={22} /></div>
                                    <div>
                                        <p className="text-xs font-extrabold uppercase tracking-[0.14em] text-emerald-600">Field analysis</p>
                                        <h2 className="mt-1 text-xl font-extrabold text-slate-900 sm:text-2xl">Enter your soil parameters</h2>
                                        <p className="mt-1 text-sm leading-relaxed text-slate-500">Use your latest soil-test values for the most reliable result.</p>
                                    </div>
                                </div>
                                <form className="grid grid-cols-1 gap-5 sm:grid-cols-2 sm:gap-6" onSubmit={handlePredictClick}>
                                    <div className="sm:col-span-2 space-y-2 mb-2">
                                        <label className="text-xs font-extrabold uppercase tracking-[0.1em] text-slate-600">What are you growing?</label>
                                        <div className="grid grid-cols-1 gap-2 mt-2 sm:grid-cols-3">
                                            {[
                                                { value: 'field_crops', label: '🌾 Field Crops', desc: 'Rice, Wheat, Maize...' },
                                                { value: 'vegetables',  label: '🥦 Vegetables',  desc: 'Tomato, Potato...' },
                                                { value: 'flowers',     label: '🌸 Flowers',     desc: 'Rose, Tulip...' },
                                            ].map(opt => (
                                                <button key={opt.value} type="button"
                                                    onClick={() => setFormData({ ...formData, category: opt.value })}
                                                    className={`rounded-xl border-2 px-3 py-3 text-center transition ${formData.category === opt.value ? 'border-emerald-500 bg-emerald-50' : 'border-slate-200 bg-white hover:border-emerald-300'}`}>
                                                    <div className="text-base font-semibold">{opt.label}</div>
                                                    <div className="text-[11px] text-slate-400 mt-0.5">{opt.desc}</div>
                                                </button>
                                            ))}
                                        </div>
                                    </div>
                                    {soilFields.map((field) => (
                                        <div key={field.key} className="space-y-2">
                                            <div className="flex items-center justify-between gap-3">
                                                <label htmlFor={field.key} className="text-xs font-extrabold uppercase tracking-[0.1em] text-slate-600">{field.label}</label>
                                                <span className="text-xs font-medium text-slate-400">{field.unit}</span>
                                            </div>
                                            <input
                                                id={field.key}
                                                type="number"
                                                step="any"
                                                inputMode="decimal"
                                                name={field.key}
                                                value={formData[field.key]}
                                                onChange={handleChange}
                                                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm font-medium text-slate-800 placeholder:font-normal placeholder:text-slate-400 outline-none transition focus:border-emerald-500 focus:bg-white focus:ring-4 focus:ring-emerald-100"
                                                placeholder={field.placeholder}
                                            />
                                        </div>
                                    ))}
                                    <div className="pt-2 sm:col-span-2">
                                        <button type="submit" disabled={isLoading} className="group flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 px-5 py-4 text-sm font-bold text-white shadow-lg shadow-emerald-700/20 transition hover:bg-emerald-800 focus-visible:ring-4 focus-visible:ring-emerald-200 disabled:cursor-not-allowed disabled:opacity-60 sm:text-base">
                                            {isLoading ? 'Analyzing your field data...' : 'Generate crop recommendation'}
                                            {!isLoading && <ArrowRight size={18} className="transition-transform group-hover:translate-x-1" />}
                                        </button>
                                        <p className="mt-3 text-center text-xs text-slate-400">Your values are used only to prepare this recommendation.</p>
                                    </div>
                                </form>

                                    {error && (
                                        <div className="mt-6 p-4 bg-red-50 border border-red-200 text-red-600 text-sm rounded-xl">
                                            {error}
                                        </div>
                                    )}
                            </section>

                            <aside className="bg-[#143c2b] p-6 text-white sm:p-8 lg:p-10">
                                <div className="flex h-full flex-col">
                                    <div className="grid h-12 w-12 place-items-center rounded-2xl bg-white/10 text-lime-200"><Leaf size={24} /></div>
                                    <p className="mt-8 text-xs font-bold uppercase tracking-[0.16em] text-lime-200">Your field guide</p>
                                    <h3 className="mt-3 text-2xl font-bold leading-tight">Better decisions start with good data.</h3>
                                    <p className="mt-4 text-sm leading-relaxed text-emerald-100/75">Enter the values from your soil test along with local weather conditions to generate your crop report.</p>
                                    <div className="mt-8 space-y-5 border-t border-white/15 pt-7">
                                        <div><span className="text-xs font-bold text-lime-200">01</span><p className="mt-1 text-sm font-semibold">Choose a crop category</p></div>
                                        <div><span className="text-xs font-bold text-lime-200">02</span><p className="mt-1 text-sm font-semibold">Add soil and climate readings</p></div>
                                        <div><span className="text-xs font-bold text-lime-200">03</span><p className="mt-1 text-sm font-semibold">Review your recommendation</p></div>
                                    </div>
                                </div>
                            </aside>
                        </div>

                    {/* Full Report Card */}
                        {report && <ReportCard report={report} />}
                        {report && historyNotice && <p role="status" className="mt-3 text-center text-sm text-slate-600">{historyNotice}</p>}
                    </main>

                    {/* Bottom Info Section */}
                    <div className="bg-white py-12 sm:py-16">
                        <div className="max-w-5xl mx-auto px-4 sm:px-6">
                            <div className="text-center mb-10">
                              <p className="text-xs font-semibold tracking-widest uppercase text-green-600 mb-2 font-roboto">Insights</p>
                              <h2 className="text-2xl sm:text-3xl font-extrabold text-slate-800 mb-3">Analysis Overview</h2>
                              <div className="h-1 w-16 bg-green-600 mx-auto rounded-full" />
                            </div>
                            <AdvantagesDisadvantages items={items} />
                        </div>
                    </div>
                </div>
    );
};

export default CropRecommendation;
