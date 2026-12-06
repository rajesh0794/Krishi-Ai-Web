import React, { useState } from 'react';
import { BiChevronUp } from 'react-icons/bi';

const faqs = [
  { question: 'What is Krishi-AI?', answer: 'Krishi-AI brings crop planning, plant and soil photo analysis, field mapping, irrigation sketches and agricultural resources together in one web application.' },
  { question: 'How does Digital Farm Twin work?', answer: 'Draw your field boundary on the map, enter planting spacing and generate an estimated layout. You can explore it in 3D and export the mapped plan as GeoJSON or PDF.' },
  { question: 'Can a soil photo measure nutrients or pH?', answer: 'No. A photo can describe visible features, but NPK, pH and other chemical properties require a soil test. You can enter measured values in the soil quality tool.' },
  { question: 'How are crop suggestions generated?', answer: 'The crop recommendation tool uses the soil and climate values you enter with a category model. Its model score is not a guarantee of harvest success; check local conditions and seek advice before planting.' },
  { question: 'Can the plant tools confirm a disease?', answer: 'Plant photos can help highlight visible symptoms and possible conditions, but they do not guarantee a diagnosis. Consult a local plant health expert when a result is unclear.' },
  { question: 'Can I plan irrigation on my field?', answer: 'The irrigation planner lets you sketch layouts on a drawn or imported field boundary. The layouts are preliminary and do not calculate pipe sizing, pressure or verified coverage.' },
  { question: 'How does the fertilizer scanner work?', answer: 'Upload a fertilizer bag photo to read label details and review general guidance. Its calculator scales a rate you provide; it does not prescribe a dose.' },
  { question: 'Where do crop prices and government information come from?', answer: 'The prices page displays reported mandi records when its government data service is configured. Scheme pages link to official sources; check current eligibility and application dates there.' },
  { question: 'Are my farm plans saved automatically?', answer: 'Farm Twin layouts and mapped soil samples should be exported before leaving the page. Soil quality samples can be explicitly saved in your browser.' },
  { question: 'Do these tools need an internet connection?', answer: 'Online services such as AI image analysis, map tiles, government data and weather require a connection and may need configured API services.' },
];

export default function FAQ() {
  const [active, setActive] = useState(null);
  const [count, setCount] = useState(6);
  return <section className="bg-white py-12 font-poppins"><div className="mx-auto max-w-2xl px-5"><div className="mb-8 text-center"><p className="mb-2 text-xs font-semibold uppercase tracking-widest text-green-600">Support</p><h2 className="mb-3 text-2xl font-bold text-slate-800 sm:text-3xl">Frequently Asked Questions</h2><div className="mx-auto h-1 w-12 rounded-full bg-green-600" /></div>
    <div className="space-y-4">{faqs.slice(0, count).map((faq, index) => <div key={faq.question} className="border-b border-green-100"><button type="button" onClick={() => setActive(active === index ? null : index)} aria-expanded={active === index} className="flex w-full items-center justify-between gap-4 py-4 text-left"><span className={`font-semibold ${active === index ? 'text-green-700' : 'text-slate-800'}`}>{faq.question}</span><BiChevronUp className={`h-5 w-5 shrink-0 transition-transform ${active === index ? 'rotate-180 text-green-700' : 'text-slate-400'}`} /></button>{active === index && <p className="mb-4 text-sm leading-relaxed text-slate-600">{faq.answer}</p>}</div>)}</div>
    {count < faqs.length && <div className="mt-10 text-center"><button type="button" onClick={() => setCount(prev => Math.min(prev + 4, faqs.length))} className="text-xs font-bold uppercase tracking-wider text-slate-600 hover:text-green-700">+ Load more questions</button></div>}
  </div></section>;
}
