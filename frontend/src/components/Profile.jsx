import React, { useEffect, useState } from 'react';
import { doc, getDoc, setDoc } from 'firebase/firestore';
import { updateProfile } from 'firebase/auth';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, ArrowRight, CheckCircle2, CircleUserRound, Clock3, Droplets, FlaskConical, Leaf, LogOut, Map, Pencil, ShieldCheck, Sprout, Wheat } from 'lucide-react';
import { db } from '../lib/firebase';
import { useAuth } from '../context/AuthContext';
import { getRecentCropRecommendations } from '../lib/cropHistory';

const EMPTY_FARM = { name: '', village: '', district: '', state: '', area: '', areaUnit: 'acres', crops: '', irrigation: '' };
const INPUT = 'mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100';
const SOIL_KEY = 'krishi-soil-quality-history-v1';
const quickLinks = [
  { to: '/farm-twin', label: 'Digital Farm Twin', icon: Map },
  { to: '/crop_recommendation', label: 'Crop recommendations', icon: Wheat },
  { to: '/soil/quality', label: 'Soil quality', icon: FlaskConical },
  { to: '/disease', label: 'Plant health', icon: Leaf },
  { to: '/govt-schemes', label: 'Government schemes', icon: ShieldCheck },
];

function soilSamples() {
  try { const value = JSON.parse(localStorage.getItem(SOIL_KEY) || '[]'); return Array.isArray(value) ? value.slice(0, 5) : []; } catch { return []; }
}
function displayDate(value) {
  if (!value) return 'Date unavailable';
  const date = value?.toDate ? value.toDate() : new Date(value);
  return Number.isNaN(date.getTime()) ? 'Date unavailable' : date.toLocaleDateString();
}
function fromProfile(data, user) {
  const names = (user?.displayName || '').trim().split(/\s+/);
  return { firstName: data?.firstName ?? names[0] ?? '', lastName: data?.lastName ?? names.slice(1).join(' '), farm: { ...EMPTY_FARM, ...(data?.farm || {}) } };
}

export default function Profile() {
  const { currentUser, logout, resetPassword } = useAuth();
  const navigate = useNavigate();
  const [profile, setProfile] = useState(null);
  const [draft, setDraft] = useState(null);
  const [editing, setEditing] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [cropHistory, setCropHistory] = useState([]);
  const [historyError, setHistoryError] = useState('');
  const [soilHistory] = useState(soilSamples);

  useEffect(() => {
    if (!currentUser) return undefined;
    let active = true;
    setLoading(true); setError(''); setCropHistory([]); setHistoryError('');
    getDoc(doc(db, 'users', currentUser.uid)).then(snapshot => {
      if (!active) return;
      const data = snapshot.exists() ? snapshot.data() : {};
      setProfile({ ...fromProfile(data, currentUser), role: data.role || 'farmer', photoURL: data.photoURL || '' });
    }).catch(() => { if (active) setError('Could not load your saved profile. Check your connection and try again.'); })
      .finally(() => { if (active) setLoading(false); });
    getRecentCropRecommendations(currentUser.uid).then(entries => { if (active) setCropHistory(entries); })
      .catch(() => { if (active) setHistoryError('Account crop history is unavailable. Check your connection and Firestore access.'); });
    return () => { active = false; };
  }, [currentUser]);

  const edit = () => { setDraft({ firstName: profile.firstName, lastName: profile.lastName, farm: { ...profile.farm } }); setError(''); setMessage(''); setEditing(true); };
  const save = async event => {
    event.preventDefault();
    const area = draft.farm.area;
    if (area !== '' && (!Number.isFinite(Number(area)) || Number(area) <= 0)) { setError('Land area must be a positive number.'); return; }
    setSaving(true); setError(''); setMessage('');
    const updated = { firstName: draft.firstName.trim(), lastName: draft.lastName.trim(), farm: Object.fromEntries(Object.entries(draft.farm).map(([key, value]) => [key, typeof value === 'string' ? value.trim() : value])) };
    try {
      await setDoc(doc(db, 'users', currentUser.uid), updated, { merge: true });
      setProfile(prev => ({ ...prev, ...updated })); setEditing(false);
      try { await updateProfile(currentUser, { displayName: `${updated.firstName} ${updated.lastName}`.trim() }); setMessage('Profile and farm details saved.'); }
      catch { setMessage('Profile saved. Your sign-in display name could not be updated.'); }
    } catch { setError('Could not save your profile. Check your connection and Firestore access.'); }
    finally { setSaving(false); }
  };
  const passwordReset = async () => {
    setError(''); setMessage('');
    if (!currentUser.email) { setError('No email is available for this account.'); return; }
    try { await resetPassword(currentUser.email); setMessage('Password reset email sent. Check your inbox.'); }
    catch { setError('Could not send a reset email. Try again later.'); }
  };
  const signOut = async () => { try { await logout(); navigate('/', { replace: true }); } catch { setError('Could not sign out. Please try again.'); } };
  if (loading) return <div role="status" className="grid min-h-screen place-items-center pt-20 text-sm text-slate-600">Loading your profile…</div>;
  if (!profile) return <div role="alert" className="grid min-h-screen place-items-center px-4 pt-20 text-center text-sm text-red-700">{error || 'Profile unavailable.'}</div>;
  const name = `${profile.firstName} ${profile.lastName}`.trim() || currentUser.displayName || 'Your account';
  const farmFields = [['name', 'Farm name'], ['village', 'Village'], ['district', 'District'], ['state', 'State'], ['crops', 'Main crops'], ['irrigation', 'Irrigation type']];

  return <div className="min-h-screen bg-[#f2f6f1] px-4 pb-20 pt-24 text-slate-900 sm:px-6 sm:pt-28">
    <main className="mx-auto max-w-7xl">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <Link to="/" className="inline-flex items-center gap-2 text-sm font-semibold text-slate-500 transition hover:text-emerald-800"><ArrowLeft size={16} /> Back to home</Link>
        <span className="text-xs font-semibold text-slate-400">Your space on Krishi-AI</span>
      </div>
      {error && <p role="alert" className="mb-5 rounded-2xl border border-red-100 bg-red-50 p-4 text-sm text-red-700">{error}</p>}
      {message && <p role="status" className="mb-5 rounded-2xl border border-emerald-100 bg-emerald-50 p-4 text-sm text-emerald-800">{message}</p>}
      <div className="grid items-start gap-6 lg:grid-cols-[250px_minmax(0,1fr)]">
        <aside className="rounded-3xl border border-emerald-950/5 bg-white p-5 shadow-[0_12px_35px_-25px_rgba(13,55,35,0.25)] lg:sticky lg:top-24">
          <div className="flex items-center gap-3 border-b border-slate-100 pb-5">
            <span className="grid h-11 w-11 shrink-0 place-items-center overflow-hidden rounded-xl bg-emerald-50 text-emerald-700">{profile.photoURL || currentUser.photoURL ? <img src={profile.photoURL || currentUser.photoURL} alt="" className="h-full w-full object-cover" /> : <CircleUserRound size={25} />}</span>
            <div className="min-w-0"><p className="truncate text-sm font-extrabold text-slate-900">{name}</p><p className="mt-0.5 text-xs capitalize text-slate-500">{profile.role} account</p></div>
          </div>
          <nav aria-label="Profile sections" className="mt-4 grid grid-cols-2 gap-1 lg:grid-cols-1">
            {[['#overview', 'Overview', CircleUserRound], ['#my-farm', 'My farm', Sprout], ['#quick-access', 'Quick access', ArrowRight], ['#activity', 'Activity', Clock3], ['#settings', 'Settings', ShieldCheck]].map(([href, label, Icon]) => <a key={href} href={href} className="flex items-center gap-3 rounded-xl px-3 py-3 text-sm font-semibold text-slate-600 transition hover:bg-emerald-50 hover:text-emerald-800"><Icon size={17} className="text-emerald-600" />{label}</a>)}
          </nav>
          <div className="mt-5 hidden rounded-2xl bg-emerald-50 p-4 lg:block"><Sprout size={20} className="text-emerald-700" /><p className="mt-3 text-sm font-bold text-emerald-900">Your farm, your way.</p><p className="mt-1 text-xs leading-relaxed text-emerald-800/70">Keep your details handy as you explore the tools.</p></div>
        </aside>
        <div className="min-w-0 space-y-6">
          <section id="overview" className="relative scroll-mt-24 overflow-hidden rounded-[28px] bg-[#103e2d] p-6 text-white shadow-[0_20px_50px_-26px_rgba(5,46,30,0.5)] sm:p-9">
            <div aria-hidden="true" className="pointer-events-none absolute -right-16 -top-24 h-72 w-72 rounded-full border-[38px] border-white/5 shadow-[0_0_0_32px_rgba(255,255,255,0.03)]" />
            <div className="relative flex flex-wrap items-start justify-between gap-5"><div><p className="text-xs font-bold uppercase tracking-[0.2em] text-lime-300">Your account</p><h1 className="mt-3 text-3xl font-extrabold tracking-tight sm:text-4xl">Welcome, {profile.firstName || 'farmer'}.</h1><p className="mt-2 max-w-lg text-sm leading-relaxed text-emerald-100/75">Your profile, farm information and everyday tools, all in one place.</p></div>{!editing && <button type="button" onClick={edit} className="inline-flex items-center gap-2 rounded-xl bg-white px-4 py-2.5 text-sm font-bold text-emerald-950 transition hover:bg-emerald-50"><Pencil size={15} /> Edit profile</button>}</div>
            <div className="relative mt-8 flex flex-wrap items-center gap-4 rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur-sm sm:p-5"><div className="grid h-16 w-16 shrink-0 place-items-center overflow-hidden rounded-2xl bg-emerald-100 text-emerald-700">{profile.photoURL || currentUser.photoURL ? <img src={profile.photoURL || currentUser.photoURL} alt="Profile" className="h-full w-full object-cover" /> : <CircleUserRound size={36} />}</div><div className="min-w-0 flex-1"><h2 className="break-words text-lg font-bold">{name}</h2><p className="mt-1 break-all text-sm text-emerald-100/70">{currentUser.email || 'No email available'}</p></div><div className="flex flex-wrap gap-2"><span className="rounded-full bg-white/15 px-3 py-1.5 text-xs font-bold capitalize text-white">{profile.role}</span><span className={`inline-flex items-center gap-1 rounded-full px-3 py-1.5 text-xs font-bold ${currentUser.emailVerified ? 'bg-lime-200 text-emerald-950' : 'bg-amber-100 text-amber-900'}`}><CheckCircle2 size={13} />{currentUser.emailVerified ? 'Email verified' : 'Email not verified'}</span></div></div>
          </section>
          {editing ? <form id="my-farm" onSubmit={save} className="scroll-mt-24 rounded-[28px] border border-slate-200/80 bg-white p-6 shadow-sm sm:p-8"><div className="flex items-center justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Your details</p><h2 className="mt-2 text-2xl font-extrabold text-slate-900">Edit profile & farm</h2><p className="mt-2 text-sm text-slate-500">Farm details are optional and saved to your account.</p></div><span className="grid h-12 w-12 place-items-center rounded-2xl bg-emerald-50 text-emerald-700"><Pencil size={20} /></span></div>
            <div className="mt-6 grid gap-4 sm:grid-cols-2">{[['firstName', 'First name'], ['lastName', 'Last name']].map(([key,label]) => <label key={key} className="text-xs font-bold text-slate-600">{label}<input maxLength={100} className={INPUT} value={draft[key]} onChange={e => setDraft(prev => ({ ...prev, [key]: e.target.value }))} /></label>)}{farmFields.map(([key,label]) => <label key={key} className="text-xs font-bold text-slate-600">{label}<input maxLength={100} className={INPUT} value={draft.farm[key]} onChange={e => setDraft(prev => ({ ...prev, farm: { ...prev.farm, [key]: e.target.value } }))} /></label>)}<label className="text-xs font-bold text-slate-600">Land area<input type="number" min="0.000001" step="any" className={INPUT} value={draft.farm.area} onChange={e => setDraft(prev => ({ ...prev, farm: { ...prev.farm, area: e.target.value } }))} /></label><label className="text-xs font-bold text-slate-600">Area unit<select className={INPUT} value={draft.farm.areaUnit} onChange={e => setDraft(prev => ({ ...prev, farm: { ...prev.farm, areaUnit: e.target.value } }))}><option value="acres">Acres</option><option value="hectares">Hectares</option></select></label></div>
            <div className="mt-7 flex flex-wrap gap-3"><button type="submit" disabled={saving} className="rounded-xl bg-emerald-700 px-5 py-3 text-sm font-bold text-white hover:bg-emerald-800 disabled:opacity-50">{saving ? 'Saving…' : 'Save changes'}</button><button type="button" disabled={saving} onClick={() => { setEditing(false); setError(''); }} className="rounded-xl border border-slate-200 px-5 py-3 text-sm font-semibold text-slate-700 hover:bg-slate-50">Cancel</button></div>
          </form> : <div className="grid gap-6 xl:grid-cols-[1.05fr_0.95fr]">
            <section id="my-farm" className="scroll-mt-24 rounded-[28px] border border-slate-200/80 bg-white p-6 shadow-sm sm:p-7"><div className="flex items-start justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Your land</p><h2 className="mt-2 text-xl font-extrabold text-slate-900">My farm</h2><p className="mt-1 text-sm text-slate-500">The details that make it yours.</p></div><span className="grid h-12 w-12 place-items-center rounded-2xl bg-emerald-50 text-emerald-700"><Sprout size={22} /></span></div>
              <div className="mt-5 rounded-2xl bg-[#f4f8f2] p-4"><p className="text-xs font-bold uppercase tracking-wider text-emerald-700">Farm name</p><p className="mt-1 text-lg font-extrabold text-slate-900">{profile.farm.name || 'Your farm'}</p><p className="mt-1 text-sm text-slate-500">{[profile.farm.village, profile.farm.district, profile.farm.state].filter(Boolean).join(', ') || 'Add your location to complete your farm profile.'}</p></div>
              <dl className="mt-3 divide-y divide-slate-100">{[['area', 'Land area'], ['crops', 'Main crops'], ['irrigation', 'Irrigation type']].map(([key,label]) => <div key={key} className="flex justify-between gap-4 py-3.5 text-sm"><dt className="text-slate-500">{label}</dt><dd className="break-words text-right font-semibold text-slate-800">{profile.farm[key] ? `${profile.farm[key]}${key === 'area' ? ` ${profile.farm.areaUnit}` : ''}` : 'Not added yet'}</dd></div>)}</dl><button type="button" onClick={edit} className="mt-3 inline-flex items-center gap-2 text-sm font-bold text-emerald-700 hover:underline"><Pencil size={15} /> Edit farm details</button>
            </section>
            <section id="quick-access" className="scroll-mt-24 rounded-[28px] border border-slate-200/80 bg-white p-6 shadow-sm sm:p-7"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Pick up where you left off</p><h2 className="mt-2 text-xl font-extrabold text-slate-900">Quick access</h2><p className="mt-1 text-sm text-slate-500">Your farming tools, one tap away.</p></div><div className="mt-5 space-y-2">{quickLinks.map(({ to, label, icon: Icon }) => <Link key={to} to={to} className="group flex items-center gap-3 rounded-2xl border border-slate-100 p-3 text-sm font-semibold text-slate-700 transition hover:border-emerald-100 hover:bg-emerald-50"><span className="grid h-9 w-9 place-items-center rounded-xl bg-emerald-50 text-emerald-700 group-hover:bg-white"><Icon size={18} /></span><span className="flex-1">{label}</span><ArrowRight size={16} className="text-slate-400 group-hover:text-emerald-700" /></Link>)}</div></section>
          </div>}
          <section id="activity" className="scroll-mt-24 rounded-[28px] border border-slate-200/80 bg-white p-6 shadow-sm sm:p-8"><div className="flex flex-wrap items-center justify-between gap-3"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Your records</p><h2 className="mt-2 text-xl font-extrabold text-slate-900">Recent activity</h2><p className="mt-1 text-sm text-slate-500">A quick look at your latest saved information.</p></div><span className="grid h-12 w-12 place-items-center rounded-2xl bg-emerald-50 text-emerald-700"><Clock3 size={22} /></span></div>
            <div className="mt-5 grid gap-4 md:grid-cols-2"><div className="rounded-2xl bg-[#f6f8f5] p-5"><div className="flex items-center gap-2"><Wheat size={18} className="text-emerald-700" /><h3 className="font-bold text-slate-900">Crop recommendations</h3></div><p className="mt-1 text-xs leading-relaxed text-slate-500">Account-saved when Firestore is available.</p>{historyError ? <p className="mt-4 text-sm text-amber-800">{historyError}</p> : cropHistory.length ? <ul className="mt-4 space-y-3">{cropHistory.map(item => <li key={item.id} className="text-sm"><details><summary className="flex cursor-pointer list-none justify-between gap-3"><span className="font-semibold capitalize text-slate-800">{item.prediction} <span className="text-xs font-normal text-emerald-700">View details</span></span><span className="text-slate-500">{displayDate(item.createdAt)}</span></summary><div className="mt-2 rounded-xl bg-white p-3 text-xs leading-relaxed text-slate-600">{item.confidence != null && <p>Model score: {item.confidence}%</p>}{item.inputs && <dl className="mt-1 space-y-1">{Object.entries(item.inputs).map(([key, value]) => <div key={key} className="flex justify-between gap-3"><dt>{key}</dt><dd>{String(value)}</dd></div>)}</dl>}</div></details></li>)}</ul> : <p className="mt-4 text-sm text-slate-500">No account-saved recommendations yet.</p>}<Link to="/crop_recommendation" className="mt-4 inline-flex items-center gap-1 text-sm font-bold text-emerald-700 hover:underline">Open crop recommendations <ArrowRight size={15} /></Link></div>
              <div className="rounded-2xl bg-[#f6f8f5] p-5"><div className="flex items-center gap-2"><FlaskConical size={18} className="text-emerald-700" /><h3 className="font-bold text-slate-900">Soil samples</h3></div><p className="mt-1 text-xs leading-relaxed text-slate-500">Browser-only and shared with other users of this browser; not synced to your account.</p>{soilHistory.length ? <ul className="mt-4 space-y-3">{soilHistory.map((entry, i) => <li key={`${entry.date}-${i}`} className="flex justify-between gap-3 text-sm"><span className="font-semibold text-slate-800">{entry.site || 'Unnamed sample'}</span><span className="text-slate-500">{displayDate(entry.date)}</span></li>)}</ul> : <p className="mt-4 text-sm text-slate-500">No browser-saved samples yet.</p>}<Link to="/soil/quality" className="mt-4 inline-flex items-center gap-1 text-sm font-bold text-emerald-700 hover:underline">Open soil quality <ArrowRight size={15} /></Link></div></div>
          </section>
          <section id="settings" className="scroll-mt-24 rounded-[28px] border border-slate-200/80 bg-white p-6 shadow-sm sm:p-8"><div className="flex items-center gap-3"><span className="grid h-12 w-12 place-items-center rounded-2xl bg-emerald-50 text-emerald-700"><ShieldCheck size={21} /></span><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Account</p><h2 className="mt-1 text-xl font-extrabold text-slate-900">Settings & privacy</h2></div></div><p className="mt-4 max-w-3xl text-sm leading-relaxed text-slate-600">Your name and optional farm details are stored in your account. Your photo comes from your existing profile or sign-in provider. Soil samples are stored separately in this browser.</p><div className="mt-5 flex flex-wrap gap-3"><button type="button" onClick={passwordReset} className="rounded-xl border border-emerald-200 px-4 py-3 text-sm font-bold text-emerald-700 hover:bg-emerald-50">Send password reset email</button><button type="button" onClick={signOut} className="inline-flex items-center gap-2 rounded-xl border border-slate-200 px-4 py-3 text-sm font-bold text-slate-700 hover:bg-slate-50"><LogOut size={16} /> Sign out</button></div></section>
        </div>
      </div>
    </main>
  </div>;
}
