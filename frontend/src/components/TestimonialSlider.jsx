import { Link } from 'react-router-dom';
import { Map, Leaf, Wheat, ArrowRight } from 'lucide-react';

const examples = [
  { icon: Map, title: 'Plan a field', text: 'Draw your boundary in Farm Twin, try different planting spacings and explore a 3D layout.', link: '/farm-twin', action: 'Open Farm Twin' },
  { icon: Leaf, title: 'Review a plant photo', text: 'Upload a photo to explore visible symptoms and prepare questions for a local plant health expert.', link: '/disease', action: 'Explore plant health' },
  { icon: Wheat, title: 'Compare crop options', text: 'Enter soil and climate readings, then review crop suggestions alongside local growing conditions.', link: '/crop_recommendation', action: 'Explore crop tools' },
];

export default function TestimonialSlider() {
  return <section className="bg-white px-4 py-16 font-poppins"><div className="mx-auto max-w-6xl">
    <div className="mb-10 text-center"><p className="mb-2 text-xs font-semibold uppercase tracking-widest text-green-600">On your farm</p><h2 className="mb-3 text-2xl font-bold text-slate-800 sm:text-3xl">Ways to use Krishi-AI</h2><div className="mx-auto h-1 w-16 rounded-full bg-green-600" /><p className="mx-auto mt-4 max-w-xl text-sm leading-relaxed text-slate-500">A few examples of how the tools can support your planning.</p></div>
    <div className="grid gap-5 md:grid-cols-3">{examples.map(({ icon: Icon, title, text, link, action }) => <article key={title} className="flex flex-col rounded-2xl border border-emerald-100 bg-emerald-50/40 p-6"><span className="grid h-12 w-12 place-items-center rounded-xl bg-white text-emerald-700"><Icon size={23} /></span><h3 className="mt-5 text-lg font-bold text-slate-900">{title}</h3><p className="mt-2 text-sm leading-relaxed text-slate-600">{text}</p><Link to={link} className="mt-auto inline-flex items-center gap-2 pt-5 text-sm font-bold text-emerald-700 hover:underline">{action}<ArrowRight size={15} /></Link></article>)}</div>
  </div></section>;
}
