import React from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, ArrowLeft } from 'lucide-react';

export default function MushroomEdibility() {
  return <div className="min-h-screen bg-[#f7faf8] px-4 pb-20 pt-24 sm:px-6"><main className="mx-auto max-w-2xl"><Link to="/explore" className="inline-flex items-center gap-2 text-sm font-semibold text-emerald-700 hover:underline"><ArrowLeft size={16} /> Back to Explore</Link><section className="mt-6 rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-10"><span className="grid h-12 w-12 place-items-center rounded-xl bg-amber-50 text-amber-700"><AlertTriangle size={24} /></span><h1 className="mt-5 text-2xl font-extrabold text-slate-900 sm:text-3xl">Mushroom photo checker unavailable</h1><p className="mt-4 text-sm leading-relaxed text-slate-600">Image-based mushroom identification is not currently supported by the connected API. The page cannot determine whether a mushroom is edible.</p><p className="mt-5 rounded-xl bg-amber-50 p-4 text-sm leading-relaxed text-amber-900">Do not eat a wild mushroom based on a photo or an app prediction. Consult a qualified local mushroom expert for identification.</p></section></main></div>;
}
