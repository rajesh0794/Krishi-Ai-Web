import React, { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { CircleMarker, MapContainer, Polygon, Popup, TileLayer, useMap, useMapEvents } from 'react-leaflet';
import { MapPin } from 'lucide-react';
import { parseGeoJSONBoundary } from '../irrigation/irrigation';
import { validateBoundary } from '../farm/geometry';
import 'leaflet/dist/leaflet.css';

const input = 'mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm outline-none focus:border-emerald-500 focus:ring-2 focus:ring-emerald-100';
const empty = { name: '', lat: '', lng: '', nitrogen: '', phosphorus: '', potassium: '', ph: '' };

function ClickMap({ onPoint }) { useMapEvents({ click: e => onPoint([e.latlng.lat, e.latlng.lng]) }); return null; }
function FitBoundary({ boundary }) {
  const map = useMap();
  useEffect(() => { if (boundary.length) map.fitBounds(boundary, { padding: [30, 30], maxZoom: 19 }); }, [boundary, map]);
  return null;
}

function contains(point, polygon) {
  let inside = false;
  const [lat, lng] = point;
  for (let i = 0, j = polygon.length - 1; i < polygon.length; j = i++) {
    const [a, b] = polygon[i], [c, d] = polygon[j];
    if ((a > lat) !== (c > lat) && lng < (d - b) * (lat - a) / (c - a) + b) inside = !inside;
  }
  return inside;
}

export default function NutrientMap() {
  const { state, hash } = useLocation();
  const incoming = state?.farm?.boundary;
  const [boundary, setBoundary] = useState(() => Array.isArray(incoming) && !validateBoundary(incoming) ? incoming : []);
  const [sample, setSample] = useState(empty);
  const [samples, setSamples] = useState([]);
  const [error, setError] = useState('');
  const [drawing, setDrawing] = useState(false);
  const [draft, setDraft] = useState([]);
  useEffect(() => {
    if (hash === '#nutrient-map') document.getElementById('nutrient-map')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }, [hash]);
  const setPoint = ([lat, lng]) => {
    if (drawing) setDraft(prev => [...prev, [lat, lng]]);
    else setSample(prev => ({ ...prev, lat: lat.toFixed(6), lng: lng.toFixed(6) }));
  };
  const finishBoundary = () => {
    const problem = validateBoundary(draft);
    if (problem) { setError(problem); return; }
    setBoundary(draft); setSamples([]); setDraft([]); setDrawing(false); setError('');
  };
  const importBoundary = async event => {
    const file = event.target.files?.[0];
    if (!file) return;
    try {
      if (file.size > 2 * 1024 * 1024) throw new Error('Boundary file must be 2 MB or smaller.');
      const next = parseGeoJSONBoundary(await file.text());
      setBoundary(next); setSamples([]); setDraft([]); setDrawing(false); setError('');
    } catch (err) { setError(err.message); }
    event.target.value = '';
  };
  const addSample = event => {
    event.preventDefault();
    const lat = Number(sample.lat), lng = Number(sample.lng);
    const fields = ['nitrogen', 'phosphorus', 'potassium', 'ph'];
    if (!boundary.length || drawing) { setError('Finish drawing or import a field boundary first.'); return; }
    if (!sample.lat.trim() || !sample.lng.trim() || !Number.isFinite(lat) || !Number.isFinite(lng) || !contains([lat, lng], boundary)) { setError('Choose a sample location inside the field.'); return; }
    if (!fields.some(key => sample[key].trim())) { setError('Enter at least one soil test value.'); return; }
    if (fields.some(key => sample[key].trim() && (!Number.isFinite(Number(sample[key])) || Number(sample[key]) < 0 || (key === 'ph' && Number(sample[key]) > 14)))) { setError('Nutrient values must be non-negative and pH must be between 0 and 14.'); return; }
    setSamples(prev => [...prev, { ...sample, name: sample.name.trim() || `Sample ${prev.length + 1}`, lat, lng }]);
    setSample(empty); setError('');
  };
  const exportSamples = () => {
    const features = [
      { type: 'Feature', properties: { type: 'boundary' }, geometry: { type: 'Polygon', coordinates: [[...boundary, boundary[0]].map(([lat, lng]) => [lng, lat])] } },
      ...samples.map(s => ({ type: 'Feature', properties: { type: 'soil_sample', name: s.name, nutrient_unit: 'kg/ha', nitrogen: s.nitrogen === '' ? null : Number(s.nitrogen), phosphorus: s.phosphorus === '' ? null : Number(s.phosphorus), potassium: s.potassium === '' ? null : Number(s.potassium), ph: s.ph === '' ? null : Number(s.ph) }, geometry: { type: 'Point', coordinates: [s.lng, s.lat] } })),
    ];
    const url = URL.createObjectURL(new Blob([JSON.stringify({ type: 'FeatureCollection', features }, null, 2)], { type: 'application/geo+json' }));
    const link = document.createElement('a'); link.href = url; link.download = 'soil-samples.geojson'; link.click(); setTimeout(() => URL.revokeObjectURL(url), 1000);
  };

  return <section id="nutrient-map" className="scroll-mt-24 rounded-3xl border border-slate-200 bg-white p-6 shadow-lg sm:p-8">
    <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Precision planning</p><h2 className="mt-2 text-2xl font-extrabold text-slate-900">Soil sample map</h2><p className="mt-2 max-w-2xl text-sm text-slate-600">Map measured soil test results at the locations where samples were collected.</p></div><Link className="text-sm font-bold text-emerald-700 hover:underline" to="/farm-twin">Open Farm Twin</Link></div>
    <div className="mt-5 flex flex-wrap gap-3"><button type="button" onClick={() => { setDrawing(true); setDraft([]); setError(''); }} className="rounded-xl border border-emerald-200 px-4 py-3 text-sm font-semibold text-emerald-800 hover:bg-emerald-50">Draw field</button>{drawing && <><button type="button" onClick={finishBoundary} className="rounded-xl bg-emerald-700 px-4 py-3 text-sm font-semibold text-white">Finish boundary</button><button type="button" onClick={() => setDraft(prev => prev.slice(0, -1))} disabled={!draft.length} className="rounded-xl border border-slate-200 px-4 py-3 text-sm disabled:opacity-40">Undo corner</button><button type="button" onClick={() => { setDrawing(false); setDraft([]); setError(''); }} className="rounded-xl border border-slate-200 px-4 py-3 text-sm">Cancel drawing</button></>}<label className="cursor-pointer rounded-xl border border-emerald-200 px-4 py-3 text-sm font-semibold text-emerald-800 hover:bg-emerald-50">Import field GeoJSON<input type="file" accept=".geojson,.json,application/json" className="sr-only" onChange={importBoundary} /></label><button type="button" disabled={!boundary.length || !samples.length} onClick={exportSamples} className="rounded-xl border border-slate-200 px-4 py-3 text-sm font-semibold text-slate-700 disabled:opacity-40">Export samples GeoJSON</button></div>
    <p className="mt-3 text-xs leading-relaxed text-slate-500">Draw a field here, transfer one from Farm Twin or import its GeoJSON. Replacing a boundary clears current samples; export them first if needed. Data stays in this page until exported and is lost on reload.</p>
    <div className="mt-5 overflow-hidden rounded-2xl border border-slate-200"><MapContainer center={boundary[0] || [20.5937, 78.9629]} zoom={boundary.length ? 17 : 4} scrollWheelZoom className="h-80 w-full" style={{ zIndex: 0 }}><TileLayer attribution='&copy; OpenStreetMap contributors' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" /><FitBoundary boundary={boundary} /><ClickMap onPoint={setPoint} />{boundary.length > 0 && <Polygon positions={boundary} pathOptions={{ color: '#047857', fillOpacity: 0.08 }} />}{draft.length >= 3 && <Polygon positions={draft} pathOptions={{ color: '#d97706', fillOpacity: 0.08 }} />}{draft.map((point, i) => <CircleMarker key={`corner-${i}`} center={point} radius={5} pathOptions={{ color: '#d97706' }} />)}{samples.map((s, i) => <CircleMarker key={i} center={[s.lat, s.lng]} radius={8} pathOptions={{ color: '#fff', weight: 2, fillColor: '#047857', fillOpacity: 1 }}><Popup><strong>{s.name}</strong><br />{['nitrogen', 'phosphorus', 'potassium'].filter(k => s[k] !== '').map(k => <div key={k}>{k}: {s[k]} kg/ha</div>)}{s.ph !== '' && <div>pH: {s.ph}</div>}</Popup></CircleMarker>)}</MapContainer></div>
    <p className="mt-2 text-xs text-slate-500"><MapPin size={13} className="mr-1 inline" />{drawing ? `Click field corners in order, then finish the boundary. ${draft.length} corners added.` : 'Click inside the field to choose the next sample location, or enter coordinates below.'}</p>
    <form onSubmit={addSample} className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">{[['name','Sample name','text'],['lat','Latitude','number'],['lng','Longitude','number'],['nitrogen','Nitrogen (kg/ha)','number'],['phosphorus','Phosphorus (kg/ha)','number'],['potassium','Potassium (kg/ha)','number'],['ph','Soil pH','number']].map(([key, label, type]) => <label key={key} className="text-xs font-bold text-slate-600">{label}<input type={type} step={type === 'number' ? 'any' : undefined} value={sample[key]} onChange={e => setSample(prev => ({ ...prev, [key]: e.target.value }))} className={input} /></label>)}<button className="self-end rounded-xl bg-emerald-700 px-4 py-3 text-sm font-bold text-white hover:bg-emerald-800">Add soil sample</button></form>
    {error && <p role="alert" className="mt-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
    {samples.length > 0 && <div className="mt-5 overflow-x-auto"><table className="w-full min-w-[500px] text-left text-sm"><thead className="text-xs uppercase text-slate-500"><tr><th className="p-2">Sample</th><th className="p-2">Location</th><th className="p-2">N / P / K (kg/ha)</th><th className="p-2">pH</th><th /></tr></thead><tbody>{samples.map((s, i) => <tr key={i} className="border-t border-slate-100"><td className="p-2 font-semibold">{s.name}</td><td className="p-2">{s.lat.toFixed(5)}, {s.lng.toFixed(5)}</td><td className="p-2">{[s.nitrogen, s.phosphorus, s.potassium].map(v => v === '' ? '—' : v).join(' / ')}</td><td className="p-2">{s.ph || '—'}</td><td><button type="button" onClick={() => setSamples(prev => prev.filter((_, index) => index !== i))} className="p-2 text-red-700 hover:underline" aria-label={`Remove ${s.name}`}>Remove</button></td></tr>)}</tbody></table></div>}
    <p className="mt-5 rounded-xl bg-amber-50 p-4 text-sm leading-relaxed text-amber-900">Points show only the values you entered, in the stated units. No interpolation, nutrient deficiency classification, fertilizer rate or zone recommendation is calculated. Use laboratory reports and local agronomic advice before applying fertilizer.</p>
  </section>;
}
