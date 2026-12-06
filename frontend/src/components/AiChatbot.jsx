import React, { useState, useRef, useEffect } from 'react';
import { FaRobot, FaPaperPlane, FaSeedling, FaBookOpen, FaTimes, FaComments } from 'react-icons/fa';

const API_URL = import.meta.env.VITE_CHATBOT_API_URL || `${(import.meta.env.VITE_CROP_API_URL || 'http://localhost:8000').replace(/\/$/, '')}/api/chatbot`;
const QUICK_PROMPTS = ['How can I improve soil health?', 'Help me choose a crop', 'How can I save irrigation water?', 'How do I identify plant disease?'];

export default function AiChatbot() {
  const [isOpen, setIsOpen] = useState(false);
  const [prompt, setPrompt] = useState('');
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [expandedSources, setExpandedSources] = useState({});
  const chatEndRef = useRef(null);
  const inputRef = useRef(null);

  useEffect(() => { if (isOpen) inputRef.current?.focus(); }, [isOpen]);
  useEffect(() => { if (isOpen) chatEndRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' }); }, [messages, loading, isOpen]);

  const sendMessage = async override => {
    const message = (override ?? prompt).trim();
    if (!message || loading) return;
    setMessages(previous => [...previous, { role: 'user', content: message }]);
    setPrompt('');
    setLoading(true);
    try {
      const response = await fetch(API_URL, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ prompt: message }) });
      if (!response.ok) {
        const error = await response.json().catch(() => ({}));
        throw new Error(response.status === 429 ? 'Too many requests. Please wait a moment and try again.' : (typeof error.detail === 'string' ? error.detail : 'The assistant is temporarily unavailable. Please try again.'));
      }
      const data = await response.json();
      if (typeof data.response !== 'string' || !data.response.trim()) throw new Error('The assistant returned an empty response. Please try again.');
      setMessages(previous => [...previous, { role: 'assistant', content: data.response, sources: Array.isArray(data.sources) ? data.sources : [] }]);
    } catch (error) {
      setMessages(previous => [...previous, { role: 'assistant', content: error instanceof TypeError ? 'I could not reach the assistant. Please check that the API server is running and try again.' : error.message, sources: [] }]);
    } finally { setLoading(false); }
  };

  return <>
    <button type="button" onClick={() => setIsOpen(open => !open)} aria-label={isOpen ? 'Close farming assistant' : 'Open farming assistant'} aria-expanded={isOpen} aria-controls="farm-assistant" className="fixed bottom-6 right-6 z-50 flex h-14 w-14 items-center justify-center rounded-full bg-emerald-700 text-white shadow-xl transition hover:bg-emerald-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-emerald-700">{isOpen ? <FaTimes size={20} /> : <FaComments size={22} />}</button>
    {isOpen && <section id="farm-assistant" aria-label="Krishi-AI farming assistant" className="fixed bottom-24 right-4 z-50 flex h-[560px] max-h-[calc(100dvh-120px)] w-[390px] max-w-[calc(100vw-2rem)] flex-col overflow-hidden rounded-3xl border border-emerald-100 bg-white shadow-2xl sm:right-6">
      <header className="shrink-0 bg-emerald-950 px-5 py-4 text-white"><div className="flex items-center gap-3"><span className="grid h-11 w-11 place-items-center rounded-2xl bg-white/10 text-lime-200"><FaSeedling size={19} /></span><div className="flex-1"><p className="text-sm font-bold">Krishi-AI Assistant</p><p className="mt-1 text-xs text-emerald-100/80">Your farming knowledge companion</p></div><button type="button" onClick={() => setIsOpen(false)} aria-label="Close assistant" className="rounded-lg p-2 text-emerald-100 hover:bg-white/10"><FaTimes /></button></div></header>
      <div className="flex-1 space-y-4 overflow-y-auto bg-[#f6faf7] p-4" aria-live="polite">
        {messages.length === 0 && <div className="pt-2"><div className="rounded-2xl border border-emerald-100 bg-white p-4 shadow-sm"><div className="mb-3 grid h-9 w-9 place-items-center rounded-xl bg-emerald-100 text-emerald-700"><FaRobot /></div><p className="font-bold text-slate-900">Hello! How can I help your farm?</p><p className="mt-2 text-sm leading-relaxed text-slate-600">Ask about crops, soil, irrigation or plant health. Share your crop and location for a more useful answer.</p></div><p className="mb-2 mt-5 text-xs font-bold uppercase tracking-wider text-slate-500">Start with a question</p><div className="grid gap-2">{QUICK_PROMPTS.map(item => <button key={item} type="button" onClick={() => sendMessage(item)} className="rounded-xl border border-emerald-100 bg-white px-3 py-2.5 text-left text-sm text-emerald-900 transition hover:border-emerald-400 hover:bg-emerald-50">{item} <span className="float-right text-emerald-500">↗</span></button>)}</div></div>}
        {messages.map((message, index) => <div key={index}><div className={`flex gap-2 ${message.role === 'user' ? 'justify-end' : ''}`}>{message.role === 'assistant' && <span className="mt-1 grid h-7 w-7 shrink-0 place-items-center rounded-lg bg-emerald-100 text-emerald-700"><FaRobot size={12} /></span>}<div className={`max-w-[85%] whitespace-pre-wrap rounded-2xl px-4 py-3 text-sm leading-relaxed ${message.role === 'user' ? 'rounded-br-sm bg-emerald-700 text-white' : 'rounded-bl-sm border border-emerald-100 bg-white text-slate-800'}`}>{message.content}</div></div>{message.sources?.length > 0 && <div className="ml-9 mt-2"><button type="button" onClick={() => setExpandedSources(previous => ({ ...previous, [index]: !previous[index] }))} aria-expanded={!!expandedSources[index]} className="flex items-center gap-1 text-xs font-semibold text-emerald-700"><FaBookOpen size={10} /> {expandedSources[index] ? 'Hide' : 'View'} knowledge sources ({message.sources.length})</button>{expandedSources[index] && <ul className="mt-2 space-y-1 text-xs text-slate-500">{message.sources.map((source, i) => <li key={i}>{source.source} · {source.heading}</li>)}</ul>}</div>}</div>)}
        {loading && <div className="flex items-center gap-2 text-sm text-emerald-800"><FaRobot /> Preparing an answer…</div>}<div ref={chatEndRef} />
      </div>
      <form onSubmit={event => { event.preventDefault(); sendMessage(); }} className="shrink-0 border-t border-emerald-100 bg-white p-3"><div className="flex items-center gap-2"><label htmlFor="farm-assistant-input" className="sr-only">Ask a farming question</label><input id="farm-assistant-input" ref={inputRef} value={prompt} onChange={event => setPrompt(event.target.value)} maxLength={2000} placeholder="Ask a farming question..." className="min-w-0 flex-1 rounded-xl border border-slate-200 bg-slate-50 px-3 py-3 text-sm outline-none focus:border-emerald-500 focus:ring-2 focus:ring-emerald-100" /><button type="submit" disabled={loading || !prompt.trim()} aria-label="Send message" className="grid h-11 w-11 shrink-0 place-items-center rounded-xl bg-emerald-700 text-white hover:bg-emerald-800 disabled:opacity-40"><FaPaperPlane size={14} /></button></div><p className="mt-2 text-center text-[11px] text-slate-500">AI answers can be inaccurate; verify important decisions.</p></form>
    </section>}
  </>;
}
