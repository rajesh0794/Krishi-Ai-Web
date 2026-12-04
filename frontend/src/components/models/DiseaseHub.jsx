import React from 'react';
import bgHero from '../../assets/bgHero.png';
import '../../styles/CropDashboard.css';
import { useNavigate } from 'react-router-dom';
import { Search, Bug, Activity, Pill, Shield, Bot, FileText, BarChart3, Leaf, ArrowRight, CheckCircle2 } from 'lucide-react';

const modules = [
  { path: '/disease/identify', icon: Search, label: 'Plant Detection', desc: 'Identify plant species, detect diseases, and get remedies from photos', color: 'from-emerald-500 to-emerald-600', shadow: 'shadow-emerald-100' },
  { path: '/disease/detect', icon: Bug, label: 'Disease Detection', desc: 'Detect and classify plant diseases with AI', color: 'from-red-500 to-red-600', shadow: 'shadow-red-100' },
  { path: '/disease/severity', icon: Activity, label: 'Severity Assessment', desc: 'Assess disease severity and affected area percentage', color: 'from-orange-500 to-orange-600', shadow: 'shadow-orange-100' },
  { path: '/disease/treatment', icon: Pill, label: 'Treatment', desc: 'Get chemical and organic treatment recommendations', color: 'from-blue-500 to-blue-600', shadow: 'shadow-blue-100' },
  { path: '/disease/prevention', icon: Shield, label: 'Prevention Guide', desc: 'Learn prevention methods and best practices', color: 'from-teal-500 to-teal-600', shadow: 'shadow-teal-100' },
  { path: '/disease/chatbot', icon: Bot, label: 'AI Plant Doctor', desc: 'Chat with AI assistant about plant health', color: 'from-purple-500 to-purple-600', shadow: 'shadow-purple-100' },
  { path: '/disease/history', icon: FileText, label: 'Disease Report', desc: 'Download comprehensive PDF reports', color: 'from-indigo-500 to-indigo-600', shadow: 'shadow-indigo-100' },
  { path: '/disease/history', icon: BarChart3, label: 'History', desc: 'View disease history and analytics dashboard', color: 'from-cyan-500 to-cyan-600', shadow: 'shadow-cyan-100' },
];

const cardStyles = [
  ['from-emerald-600 to-emerald-700', 'bg-emerald-50 text-emerald-600', ['Plant identification', 'Photo analysis', 'Health insights']],
  ['from-red-600 to-red-700', 'bg-red-50 text-red-600', ['Image analysis', 'Disease identification', 'Crop selection']],
  ['from-amber-600 to-amber-700', 'bg-amber-50 text-amber-600', ['Affected area', 'Severity assessment', 'Visual analysis']],
  ['from-blue-600 to-blue-700', 'bg-blue-50 text-blue-600', ['Treatment options', 'Crop-specific guidance', 'Care recommendations']],
  ['from-teal-600 to-teal-700', 'bg-teal-50 text-teal-600', ['Preventive practices', 'Crop protection', 'Disease guidance']],
  ['from-purple-600 to-purple-700', 'bg-purple-50 text-purple-600', ['Plant health questions', 'Treatment guidance', 'Prevention advice']],
  ['from-indigo-600 to-indigo-700', 'bg-indigo-50 text-indigo-600', ['Disease reports']],
  ['from-cyan-600 to-cyan-700', 'bg-cyan-50 text-cyan-600', ['Disease history']],
];

export default function DiseaseHub() {
  const navigate = useNavigate();

  return (
    <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20 font-sans">
      {/* Hero */}
      <section className="relative isolate overflow-hidden bg-emerald-950 px-4 py-14 sm:px-6 sm:py-20">
        <div className="absolute inset-0 -z-20 bg-cover bg-center opacity-20" style={{ backgroundImage: `url(${bgHero})` }} />
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-10">
          <div className="max-w-3xl">
            <h1 className="max-w-2xl text-3xl font-extrabold tracking-tight text-white sm:text-5xl lg:text-6xl">Plant Disease Intelligence Platform</h1>
            <p className="mt-5 max-w-2xl text-base leading-relaxed text-emerald-50/80 sm:text-lg">Identify plants, explore disease symptoms, and find guidance to care for your crops.</p>
          </div>
          <div className="crop-field hidden h-48 w-72 shrink-0 overflow-hidden rounded-3xl border border-emerald-200/20 md:block" aria-hidden="true">
            <div className="crop-field-sun" />
            <div className="crop-field-hills" />
            <div className="crop-field-plants"><Leaf className="crop-field-plant crop-field-plant-small" /><Leaf className="crop-field-plant" /><Leaf className="crop-field-plant crop-field-plant-small" /></div>
          </div>
        </div>
      </section>

      <main className="relative z-10 mx-auto max-w-7xl px-4 pb-16 sm:px-6 sm:pb-20 -mt-7">
        <div className="rounded-3xl border border-slate-200 bg-white p-6 shadow-2xl shadow-emerald-950/10 sm:p-10">
          <div className="mb-10 text-center"><p className="mb-2 text-xs font-semibold uppercase tracking-widest text-green-600">Choose a module</p><h2 className="mb-3 text-2xl font-extrabold text-slate-800 sm:text-3xl">What would you like to do?</h2><div className="mx-auto h-1 w-16 rounded-full bg-green-600" /></div>
        {/* Module Cards */}
        <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
          {modules.map((mod, index) => {
            const Icon = mod.icon;
            const [gradient, iconStyle, features] = cardStyles[index];
            return (
              <button
                key={mod.label}
                onClick={() => navigate(mod.path)}
                className="group relative overflow-hidden rounded-2xl border border-slate-200 bg-white p-6 text-left transition-all duration-300 hover:shadow-xl hover:-translate-y-1 hover:border-transparent focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-green-200"
              >
                <div className={`absolute left-0 right-0 top-0 h-1.5 bg-gradient-to-r ${gradient} opacity-80`} />
                <div className={`mb-4 inline-flex h-12 w-12 items-center justify-center rounded-xl ${iconStyle}`}><Icon className="h-6 w-6" /></div>
                <h3 className="mb-2 text-lg font-extrabold text-slate-900">{mod.label}</h3>
                <p className="mb-4 text-sm leading-relaxed text-slate-500">{mod.desc}</p>
                <div className="mb-4 space-y-1.5">{features.map((feature) => <div key={feature} className="flex items-center gap-2 text-xs text-slate-400"><CheckCircle2 size={12} className="shrink-0 text-green-500" /><span>{feature}</span></div>)}</div>
                <div className="flex items-center gap-1.5 text-sm font-bold text-green-600 transition-all group-hover:gap-2">Open module <ArrowRight size={15} /></div>
              </button>
            );
          })}
        </div>

        </div>

        <div className="mt-10 rounded-3xl bg-gradient-to-br from-green-700 to-emerald-600 p-8 text-center text-white sm:p-12">
          <h2 className="mb-4 text-2xl font-extrabold sm:text-3xl">Modules work together seamlessly</h2>
          <p className="mx-auto max-w-2xl text-sm leading-relaxed text-emerald-50/80">Start by identifying your plant and examining symptoms, then explore treatment options and prevention guidance.</p>
        </div>
      </main>
    </div>
  );
}

