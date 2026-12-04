import { ArrowLeft, Sprout } from 'lucide-react';
import { Link } from 'react-router-dom';

export default function CropPageHero({ label, title, description, tip, backTo, backLabel }) {
  return (
    <section className="bg-[#e8f1e8] px-4 pb-16 pt-12 sm:px-6 sm:pb-20 sm:pt-16">
      <div className="mx-auto flex max-w-7xl flex-col justify-between gap-8 md:flex-row md:items-end">
        <div className="max-w-2xl">
          {backTo && <Link to={backTo} className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-emerald-800 transition hover:text-emerald-600"><ArrowLeft size={16} /> {backLabel || 'Back'}</Link>}
          <p className="mb-4 text-xs font-bold uppercase tracking-[0.18em] text-emerald-700">{label}</p>
          <h1 className="text-4xl font-extrabold leading-[1.08] tracking-tight text-emerald-950 sm:text-5xl lg:text-6xl">{title}</h1>
          <p className="mt-5 max-w-xl text-base leading-relaxed text-emerald-900/70 sm:text-lg">{description}</p>
        </div>
        {tip && <div className="flex max-w-xs items-center gap-4 rounded-2xl border border-emerald-900/10 bg-white/65 p-4">
          <span className="grid h-12 w-12 shrink-0 place-items-center rounded-xl bg-emerald-800 text-lime-200"><Sprout size={24} /></span>
          <p className="text-sm leading-relaxed text-emerald-900/75">{tip}</p>
        </div>}
      </div>
    </section>
  );
}
