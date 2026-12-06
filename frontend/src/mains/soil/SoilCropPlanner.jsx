import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Calculator, Sprout, Trash2 } from 'lucide-react';
import { estimateProfit, SOIL_CROP_IDEAS } from './soilCropPlanner';

const blank = () => ({ id: globalThis.crypto?.randomUUID?.() || `${Date.now()}-${Math.random()}`, crop: '', area: '', yieldPerAcre: '', price: '', costPerAcre: '' });
const inputStyle = 'mt-1.5 w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100';
const money = value => `₹${value.toLocaleString('en-IN', { maximumFractionDigits: 2 })}`;

export default function SoilCropPlanner() {
  const [soil, setSoil] = useState('');
  const [rows, setRows] = useState(() => [blank()]);
  const update = (id, key, value) => setRows(prev => prev.map(row => row.id === id ? { ...row, [key]: value } : row));
  return <div className="mt-8 space-y-6">
    <section className="rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-8">
      <div className="flex items-center gap-3"><div className="rounded-xl bg-emerald-100 p-3 text-emerald-700"><Sprout size={22} /></div><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Crop ideas</p><h2 className="mt-1 text-xl font-extrabold text-slate-900">Explore crops by soil type</h2></div></div>
      <p className="mt-4 text-sm leading-relaxed text-slate-600">Select a known or suspected soil type. These are starting ideas, not ranked recommendations; the photo analysis does not automatically set this selection.</p>
      <label className="mt-5 block max-w-sm text-xs font-bold uppercase tracking-wide text-slate-600">Soil type<select className={inputStyle} value={soil} onChange={event => setSoil(event.target.value)}><option value="">Select a soil type</option>{Object.keys(SOIL_CROP_IDEAS).map(name => <option key={name} value={name}>{name}</option>)}</select></label>
      {soil && <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">{SOIL_CROP_IDEAS[soil].map(crop => <div key={crop} className="rounded-xl border border-emerald-100 bg-emerald-50 p-4"><p className="font-bold text-emerald-900">{crop}</p><p className="mt-1 text-xs text-emerald-700">Crop to investigate locally</p></div>)}</div>}
      <p className="mt-5 rounded-xl bg-amber-50 p-4 text-sm leading-relaxed text-amber-900">Soil color alone does not establish suitability. Confirm soil type and fertility with testing, and check the season, local climate, water supply and crop-specific guidance before planting.</p>
      <div className="mt-5 flex flex-wrap gap-x-6 gap-y-3"><Link to="/crop_recommendation" className="inline-flex items-center gap-2 text-sm font-bold text-emerald-700 hover:underline">Use soil and climate readings <ArrowRight size={15} /></Link><Link to="/soil/quality" className="inline-flex items-center gap-2 text-sm font-bold text-emerald-700 hover:underline">Record soil test values <ArrowRight size={15} /></Link></div>
    </section>
    <section className="rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-8">
      <div className="flex items-center gap-3"><div className="rounded-xl bg-amber-100 p-3 text-amber-700"><Calculator size={22} /></div><div><p className="text-xs font-bold uppercase tracking-widest text-amber-700">Compare scenarios</p><h2 className="mt-1 text-xl font-extrabold text-slate-900">Crop profit estimator</h2></div></div>
      <p className="mt-4 text-sm leading-relaxed text-slate-600">Enter your own assumptions for each crop. Calculations are estimates, not predictions of yield, price or profit.</p>
      <div className="mt-5 space-y-4">{rows.map((row, index) => {
        const result = estimateProfit(row);
        return <div key={row.id} className="rounded-2xl border border-slate-200 p-4 sm:p-5">
          <div className="flex items-center justify-between"><h3 className="font-bold text-slate-800">Scenario {index + 1}</h3>{rows.length > 1 && <button type="button" onClick={() => setRows(prev => prev.filter(item => item.id !== row.id))} className="inline-flex items-center gap-1 text-xs font-semibold text-red-700"><Trash2 size={14} /> Remove</button>}</div>
          <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">{[['crop','Crop name','text'], ['area','Area (acres)','number'], ['yieldPerAcre','Yield (kg/acre)','number'], ['price','Selling price (₹/kg)','number'], ['costPerAcre','Total cost (₹/acre)','number']].map(([key,label,type]) => <label key={key} className="text-xs font-semibold text-slate-600">{label}<input type={type} min={type === 'number' ? '0' : undefined} step={type === 'number' ? 'any' : undefined} className={inputStyle} value={row[key]} onChange={event => update(row.id, key, event.target.value)} /></label>)}</div>
          {result ? <div aria-live="polite" className="mt-4 grid grid-cols-2 gap-3 rounded-xl bg-emerald-50 p-4 sm:grid-cols-4">{[['Revenue',money(result.revenue)],['Total cost',money(result.cost)],['Net profit',money(result.profit)],['Return on cost',result.roi === null ? 'Not available' : `${result.roi.toFixed(1)}%`]].map(([label,value]) => <div key={label}><p className="text-xs text-emerald-800">{label}</p><p className="mt-1 font-extrabold text-emerald-950">{value}</p></div>)}</div> : <p className="mt-4 text-xs text-slate-500">Enter a positive area and non-negative values for yield, price and cost to calculate.</p>}
        </div>;
      })}</div>
      <button type="button" disabled={rows.length >= 5} onClick={() => setRows(prev => [...prev, blank()])} className="mt-4 rounded-xl border border-emerald-200 px-4 py-2.5 text-sm font-bold text-emerald-700 disabled:opacity-50">Add crop scenario</button>
      <p className="mt-4 text-xs leading-relaxed text-slate-500">Revenue = area × yield × selling price. Net profit = revenue − total cost. Include all applicable expenses in the cost you enter; actual outcomes can differ. <Link to="/crop_prices" className="font-semibold text-emerald-700 underline">Browse reported mandi prices</Link> and convert their units before use.</p>
    </section>
  </div>;
}
