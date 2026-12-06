import React, { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, ArrowDownRight, ArrowLeft, ArrowRight, Banknote, Bot, Camera, ChartNoAxesCombined, CloudSun, Droplets, FlaskConical, Flower2, LandPlot, Leaf, Map, Newspaper, RefreshCw, ScanLine, Search, ShieldCheck, Sprout, Wheat } from 'lucide-react';

const groups = [
  { id: 'farm', label: 'Farm & water', color: 'emerald', icon: Map, title: 'Plan the field', description: 'Map your land, explore planting positions, and sketch an irrigation layout.', tools: [
    { name: 'Digital Farm Twin', description: 'Draw a field and explore a 3D planting layout.', path: '/farm-twin', icon: LandPlot },
    { name: 'Irrigation Planner', description: 'Sketch preliminary irrigation layouts on your field.', path: '/irrigation-planner', icon: Droplets },
  ] },
  { id: 'crop', label: 'Crops', color: 'lime', icon: Wheat, title: 'Explore your crops', description: 'Use field readings, photos and crop history to explore your options.', tools: [
    { name: 'Crop Recommendation', description: 'Explore model suggestions using soil and climate readings.', path: '/crop_recommendation', icon: Sprout },
    { name: 'Crop Identification', description: 'Upload a crop photo and ask follow-up questions.', path: '/crop-identification', icon: Camera },
    { name: 'Crop Rotation', description: 'Explore an example three-year crop sequence.', path: '/crop_Rotation_AI', icon: RefreshCw },
    { name: 'Crop Prices', description: 'Browse reported mandi prices by crop and location.', path: '/crop_prices', icon: ChartNoAxesCombined },
  ] },
  { id: 'soil', label: 'Soil & nutrition', color: 'amber', icon: FlaskConical, title: 'Understand your soil', description: 'Bring together soil observations, measured values and fertilizer information.', tools: [
    { name: 'Soil Quality', description: 'Review a soil photo and record measured soil values.', path: '/soil/quality', icon: FlaskConical },
    { name: 'Soil Detection', description: 'Explore visible soil features and crop planning ideas.', path: '/soil/detection', icon: ScanLine },
    { name: 'Soil Image Analysis', description: 'Upload a photo for soil image analysis.', path: '/soil/image-analysis', icon: Camera },
    { name: 'Soil Test Input', description: 'Enter soil test readings or upload a soil report.', path: '/soil/test-input', icon: Activity },
    { name: 'Fertilizer Scanner', description: 'Read a bag label and scale an existing application rate.', path: '/soil/fertilizer', icon: Leaf },
    { name: 'NPK Calculator', description: 'Scale known nutrient rates to your field area.', path: '/npk-calculator', icon: FlaskConical },
  ] },
  { id: 'health', label: 'Plant health', color: 'rose', icon: Flower2, title: 'Care for your plants', description: 'Explore photo-based observations and ask the plant health assistant.', tools: [
    { name: 'Plant Identification', description: 'Identify a plant and review visible health symptoms.', path: '/disease/identify', icon: Search },
    { name: 'Flower Diseases', description: 'Upload a flowering plant photo for symptom analysis.', path: '/disease/flowers', icon: Flower2 },
    { name: 'Vegetable Diseases', description: 'Review visible symptoms in a vegetable plant photo.', path: '/disease/vegetables', icon: Leaf },
    { name: 'Symptom Assessment', description: 'Review visible symptoms in an affected leaf image.', path: '/disease/severity', icon: Activity },
    { name: 'AI Plant Doctor', description: 'Ask questions about plant health and prevention.', path: '/disease/chatbot', icon: Bot },
  ] },
  { id: 'resources', label: 'Resources', color: 'sky', icon: Banknote, title: 'Find useful resources', description: 'Explore agricultural information, official programmes and the farm assistant.', tools: [
    { name: 'Government Schemes', description: 'Find links to official agricultural programmes.', path: '/govt-schemes', icon: ShieldCheck },
    { name: 'Farmer Benefits', description: 'Explore eligibility guidance and official next steps.', path: '/farmer-benefits', icon: Banknote },
    { name: 'Climate', description: 'Explore available weather information.', path: '/Climate', icon: CloudSun },
    { name: 'Agriculture News', description: 'Read agricultural news and updates.', path: '/news', icon: Newspaper },
    { name: 'Krishi AI Chat', description: 'Ask the agricultural assistant a question.', path: '/Krishiai_chat', icon: Bot },
    { name: 'Mushroom Photo Checker', description: 'View information about the unavailable photo checker.', path: '/MushroomEdibility', icon: Sprout },
  ] },
];

const themes = {
  emerald: { icon: 'bg-emerald-100 text-emerald-700', line: 'from-emerald-500 to-teal-300', number: 'text-emerald-600' },
  lime: { icon: 'bg-lime-100 text-lime-700', line: 'from-lime-500 to-green-300', number: 'text-lime-700' },
  amber: { icon: 'bg-amber-100 text-amber-700', line: 'from-amber-500 to-orange-300', number: 'text-amber-700' },
  rose: { icon: 'bg-rose-100 text-rose-700', line: 'from-rose-500 to-orange-300', number: 'text-rose-700' },
  sky: { icon: 'bg-sky-100 text-sky-700', line: 'from-sky-500 to-cyan-300', number: 'text-sky-700' },
};

export default function Products() {
  const [query, setQuery] = useState('');
  const [active, setActive] = useState('all');
  const visible = useMemo(() => {
    const search = query.trim().toLowerCase();
    return groups.filter(group => active === 'all' || group.id === active).map(group => ({ ...group, tools: group.tools.filter(tool => !search || `${tool.name} ${tool.description} ${group.label}`.toLowerCase().includes(search)) })).filter(group => group.tools.length);
  }, [query, active]);
  const count = visible.reduce((sum, group) => sum + group.tools.length, 0);

  return <div className="min-h-screen bg-[#f5f8f4] pt-16 text-slate-900 sm:pt-20">
    <section className="relative isolate overflow-hidden bg-[#0b3325] px-4 pb-20 pt-10 text-white sm:px-6 sm:pb-24 sm:pt-14">
      <div aria-hidden="true" className="pointer-events-none absolute -right-24 -top-32 h-96 w-96 rounded-full border-[50px] border-emerald-400/10 shadow-[0_0_0_35px_rgba(110,231,183,0.04),0_0_0_70px_rgba(110,231,183,0.03)]" />
      <div className="relative mx-auto max-w-7xl"><Link to="/" className="inline-flex items-center gap-2 rounded-full border border-white/20 px-4 py-2 text-sm font-semibold text-emerald-50 transition hover:bg-white/10"><ArrowLeft size={16} /> Back to home</Link>
        <div className="mt-10 grid items-end gap-8 md:grid-cols-[1fr_auto]"><div><p className="text-xs font-bold uppercase tracking-[0.22em] text-lime-300">Your farming toolkit</p><h1 className="mt-4 max-w-3xl text-4xl font-extrabold leading-[1.08] tracking-tight sm:text-5xl lg:text-6xl">Explore Krishi-AI.</h1><p className="mt-5 max-w-2xl text-base leading-relaxed text-emerald-50/80">From a field boundary to a closer look at a leaf, find the tools and information for your next decision.</p></div><div className="hidden items-center gap-3 rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur-sm md:flex"><span className="grid h-12 w-12 place-items-center rounded-xl bg-lime-300 text-emerald-950"><Sprout size={24} /></span><div><p className="text-xl font-extrabold">{groups.reduce((total, group) => total + group.tools.length, 0)} tools</p><p className="text-xs text-emerald-100/80">One place to explore</p></div></div></div>
      </div>
    </section>
    <main className="relative z-10 mx-auto -mt-10 max-w-7xl px-4 pb-20 sm:px-6">
      <section className="rounded-3xl border border-emerald-950/10 bg-white p-5 shadow-[0_22px_60px_-25px_rgba(5,46,31,0.3)] sm:p-7" aria-label="Find tools">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Discover</p><h2 className="mt-1 text-xl font-extrabold text-slate-900">What would you like to do?</h2></div><label className="relative block w-full lg:max-w-sm"><span className="sr-only">Search tools</span><Search size={18} className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400" /><input value={query} onChange={event => setQuery(event.target.value)} placeholder="Search tools..." className="w-full rounded-xl border border-slate-200 bg-slate-50 py-3 pl-11 pr-4 text-sm outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100" /></label></div>
        <div className="mt-5 flex flex-wrap gap-2" aria-label="Filter tools by category">{[{ id: 'all', label: 'All tools' }, ...groups].map(group => <button type="button" key={group.id} onClick={() => setActive(group.id)} aria-pressed={active === group.id} className={`rounded-full px-4 py-2 text-xs font-bold transition ${active === group.id ? 'bg-emerald-800 text-white shadow-md' : 'bg-slate-100 text-slate-600 hover:bg-emerald-50 hover:text-emerald-800'}`}>{group.label}</button>)}</div>
      </section>
      <p className="mt-7 text-sm text-slate-500" aria-live="polite">{count} {count === 1 ? 'tool' : 'tools'} to explore</p>
      {visible.map((group, index) => { const theme = themes[group.color]; const GroupIcon = group.icon; return <section key={group.id} className="mt-10" aria-labelledby={`group-${group.id}`}>
        <div className="mb-5 flex items-end justify-between gap-4"><div><p className={`text-xs font-extrabold uppercase tracking-[0.18em] ${theme.number}`}>{String(index + 1).padStart(2, '0')} / {group.label}</p><h2 id={`group-${group.id}`} className="mt-1 text-2xl font-extrabold tracking-tight text-slate-900">{group.title}</h2><p className="mt-1 text-sm text-slate-500">{group.description}</p></div><GroupIcon className="hidden text-slate-300 sm:block" size={28} /></div>
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">{group.tools.map(({ name, description, path, icon: Icon }) => <Link key={path} to={path} className="group relative flex min-h-[185px] flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white p-6 shadow-[0_8px_0_#e3ebe4,0_14px_28px_-18px_rgba(15,45,30,0.25)] transition duration-300 hover:-translate-y-1 hover:border-emerald-200 hover:shadow-[0_12px_0_#dbe9dd,0_22px_35px_-18px_rgba(15,45,30,0.3)] focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-emerald-300 motion-reduce:transform-none motion-reduce:transition-none"><span className={`absolute inset-x-0 top-0 h-1 bg-gradient-to-r ${theme.line}`} /><span className={`grid h-11 w-11 place-items-center rounded-xl ${theme.icon}`}><Icon size={21} /></span><h3 className="mt-4 font-extrabold text-slate-900">{name}</h3><p className="mt-1 text-sm leading-relaxed text-slate-500">{description}</p><span className="mt-auto flex items-center justify-between pt-4 text-xs font-bold uppercase tracking-wider text-emerald-700">Explore tool <ArrowDownRight size={17} className="transition-transform group-hover:translate-x-1 group-hover:translate-y-1" /></span></Link>)}</div>
      </section>; })}
      {!visible.length && <div className="mt-8 rounded-2xl border border-slate-200 bg-white p-10 text-center"><Search className="mx-auto text-slate-300" size={28} /><h2 className="mt-3 font-bold text-slate-800">No tools found</h2><p className="mt-1 text-sm text-slate-500">Try a different search or category.</p><button type="button" onClick={() => { setQuery(''); setActive('all'); }} className="mt-4 inline-flex items-center gap-2 text-sm font-bold text-emerald-700">Show all tools <ArrowRight size={15} /></button></div>}
      <p className="mt-12 text-center text-xs leading-relaxed text-slate-500">Some tools require sign-in or configured data services. AI results and planning layouts are starting points for decisions, not guarantees.</p>
    </main>
  </div>;
}
