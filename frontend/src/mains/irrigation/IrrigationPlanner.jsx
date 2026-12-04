import React, { Suspense, lazy, useMemo, useRef, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { MapContainer, TileLayer, Polygon, Polyline, Circle, CircleMarker, Marker, useMap, useMapEvents } from 'react-leaflet';
import { divIcon } from 'leaflet';
import { jsPDF } from 'jspdf';
import { ArrowDownToLine, Compass, Droplets, LocateFixed, MapPin, RotateCcw, TriangleAlert, Undo2 } from 'lucide-react';
import 'leaflet/dist/leaflet.css';
import '../farm/farm-map.css';
import FarmMapSearch from '../farm/FarmMapSearch';
import PreviewBoundary from '../farm/PreviewBoundary';
import { unproject, validateBoundary } from '../farm/geometry';
import { buildIrrigationSketch, IRRIGATION_METHODS, parseGeoJSONBoundary } from './irrigation';

const FarmPreview = lazy(() => import('../farm/FarmPreview'));
const inputStyle = 'mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100';
const number = (value, digits = 1) => Number(value).toLocaleString('en-IN', { maximumFractionDigits: digits });
function MapClicks({ onClick }) { useMapEvents({ click: e => onClick([e.latlng.lat, e.latlng.lng]) }); return null; }
function NavigateMap({ center, boundary, fitRequest }) {
  const map = useMap();
  React.useEffect(() => { if (center) map.flyTo(center.slice(0, 2), center[2] || 17); }, [center, map]);
  React.useEffect(() => { if (fitRequest && boundary.length) map.fitBounds(boundary, { padding: [36, 36], maxZoom: 20 }); }, [fitRequest, map]);
  return null;
}
const markerIcon = number => divIcon({ className: 'farm-corner-icon', html: `<span>${number}</span>`, iconSize: [28, 28], iconAnchor: [14, 14] });
export default function IrrigationPlanner() {
  const location = useLocation();
  const incoming = location.state?.farm;
  const initialBoundary = Array.isArray(incoming?.boundary) && !validateBoundary(incoming.boundary) ? incoming.boundary : [];
  const [boundary, setBoundary] = useState(initialBoundary);
  const [center, setCenter] = useState(null);
  const [fitRequest, setFitRequest] = useState(initialBoundary.length ? 1 : 0);
  const [mapStyle, setMapStyle] = useState('satellite');
  const [mapError, setMapError] = useState('');
  const [mode, setMode] = useState(initialBoundary.length ? 'view' : 'boundary');
  const [waterSource, setWaterSource] = useState(null);
  const [sourceType, setSourceType] = useState('Borewell');
  const [crop, setCrop] = useState(incoming?.crop || '');
  const [method, setMethod] = useState('drip');
  const [pointSpacing, setPointSpacing] = useState(String(incoming?.spacing || 5));
  const [rowSpacing, setRowSpacing] = useState(String(incoming?.rowSpacing || 5));
  const [setback, setSetback] = useState('1');
  const [radius, setRadius] = useState('2');
  const [pricePerMetre, setPricePerMetre] = useState('');
  const [waterPerPoint, setWaterPerPoint] = useState('');
  const [plan, setPlan] = useState(null);
  const [terrain, setTerrain] = useState(null);
  const [terrainStatus, setTerrainStatus] = useState('');
  const [loadingTerrain, setLoadingTerrain] = useState(false);
  const [error, setError] = useState('');
  const terrainRequest = useRef(0);
  const validation = useMemo(() => validateBoundary(boundary), [boundary]);
  const updateBoundary = next => { terrainRequest.current += 1; setBoundary(next); setPlan(null); setTerrain(null); setLoadingTerrain(false); setTerrainStatus(''); setError(''); };
  const changeParameter = (setter, value) => { setter(value); setPlan(null); setError(''); };
  const chooseMethod = nextMethod => {
    setMethod(nextMethod);
    if (!plan) { setError(''); return; }
    try {
      setPlan(buildIrrigationSketch(boundary, nextMethod, ...[pointSpacing, rowSpacing, setback, radius].map(Number)));
      setError('');
    } catch (err) { setPlan(null); setError(err.message); }
  };
  const onMapClick = point => {
    if (mode === 'boundary') updateBoundary([...boundary, point]);
    if (mode === 'source') { setWaterSource(point); setMode('view'); }
  };
  const locate = () => {
    if (!navigator.geolocation) { setError('Location is unavailable in this browser. Search for a place instead.'); return; }
    navigator.geolocation.getCurrentPosition(({ coords }) => setCenter([coords.latitude, coords.longitude, 17]), () => setError('Location unavailable. Allow access or search for a place.'), { timeout: 10000 });
  };
  const importBoundary = async event => {
    const file = event.target.files?.[0]; event.target.value = '';
    if (!file) return;
    if (file.size > 2 * 1024 * 1024) { setError('Choose a GeoJSON file smaller than 2 MB.'); return; }
    try { const next = parseGeoJSONBoundary(await file.text()); updateBoundary(next); setMode('view'); setFitRequest(value => value + 1); }
    catch (err) { setError(err.message); }
  };
  const generate = event => {
    event.preventDefault();
    const numericInputs = [pointSpacing, rowSpacing, setback, radius];
    if (numericInputs.some(value => !String(value).trim())) { setError('Enter spacing, setback and radius values.'); return; }
    try { setPlan(buildIrrigationSketch(boundary, method, ...numericInputs.map(Number))); setMode('view'); setError(''); }
    catch (err) { setError(err.message); }
  };
  const loadTerrain = async () => {
    if (!plan) return;
    const request = ++terrainRequest.current;
    setLoadingTerrain(true); setTerrain(null); setTerrainStatus('');
    const { bounds, projection } = plan;
    const coords = [];
    for (let row = 0; row < 5; row++) for (let col = 0; col < 5; col++) {
      const p = { x: bounds.minX + (bounds.maxX - bounds.minX) * col / 4, y: bounds.minY + (bounds.maxY - bounds.minY) * row / 4 };
      const [lng, lat] = unproject(p, projection); coords.push(`${lat.toFixed(6)},${lng.toFixed(6)}`);
    }
    try {
      const url = new URL('https://api.opentopodata.org/v1/srtm90m'); url.searchParams.set('locations', coords.join('|'));
      const response = await fetch(url); if (!response.ok) throw new Error('Elevation service unavailable.');
      const data = await response.json();
      if (data.status !== 'OK' || !Array.isArray(data.results) || data.results.length !== 25 || data.results.some(p => typeof p.elevation !== 'number' || !Number.isFinite(p.elevation))) throw new Error('Elevation is not available for all samples.');
      if (request !== terrainRequest.current) return;
      setTerrain(data.results.map(p => p.elevation)); setTerrainStatus('SRTM elevation samples loaded.');
    } catch (err) { if (request === terrainRequest.current) setTerrainStatus(err.message || 'Elevation unavailable.'); }
    finally { if (request === terrainRequest.current) setLoadingTerrain(false); }
  };
  const exportGeoJSON = () => {
    const ring = [...boundary, boundary[0]].map(([lat, lng]) => [lng, lat]);
    const features = [{ type: 'Feature', properties: { kind: 'boundary', area_m2: plan.area, method: plan.method, crop, conceptual: true }, geometry: { type: 'Polygon', coordinates: [ring] } },
      ...plan.plants.map((p, index) => ({ type: 'Feature', properties: { kind: 'illustrative_point', number: index + 1, method: plan.method }, geometry: { type: 'Point', coordinates: p.coordinates } })),
      ...plan.lines.map(([a, b]) => ({ type: 'Feature', properties: { kind: 'illustrative_segment', method: plan.method }, geometry: { type: 'LineString', coordinates: [a.coordinates, b.coordinates] } }))];
    if (waterSource) features.push({ type: 'Feature', properties: { kind: 'water_source', source: sourceType, connected: false }, geometry: { type: 'Point', coordinates: [waterSource[1], waterSource[0]] } });
    const url = URL.createObjectURL(new Blob([JSON.stringify({ type: 'FeatureCollection', features })], { type: 'application/geo+json' }));
    const a = document.createElement('a'); a.href = url; a.download = 'irrigation-sketch.geojson'; a.click(); setTimeout(() => URL.revokeObjectURL(url), 1000);
  };
  const exportPDF = () => {
    const doc = new jsPDF();
    const lines = ['Conceptual irrigation sketch - not an installation plan', '', `Method: ${IRRIGATION_METHODS[plan.method].label}`, `Crop: ${crop || 'Not specified'}`, `Field area: ${plan.area.toFixed(1)} m2`, `Illustrative points: ${plan.plants.length}`, `Illustrated row segments: ${IRRIGATION_METHODS[plan.method].kind === 'lines' ? `${plan.lineLength.toFixed(1)} m` : 'not calculated'}`, `Water source: ${waterSource ? `${sourceType} (${waterSource[0].toFixed(5)}, ${waterSource[1].toFixed(5)}; unconnected)` : 'Not marked'}`, ...(water !== null ? [`User-input water total: ${(water * plan.plants.length).toFixed(1)} L/day`] : []), ...(cost !== null && IRRIGATION_METHODS[plan.method].kind === 'lines' ? [`Illustrated row material cost: INR ${(cost * plan.lineLength).toFixed(2)}`] : []), '', 'The line cost excludes the mainline, equipment and labor. Water total is based', 'only on the user-entered value per point; it is not a crop requirement.', 'This sketch does not design pipes, irrigation coverage, pressure, flow, drainage,', 'slope, pump capacity or schedules. It is not a survey.', 'Consult a qualified irrigation designer before installation.'];
    doc.setFontSize(12); doc.text(lines, 15, 20); doc.save('irrigation-sketch.pdf');
  };
  const optionalValue = input => input.trim() !== '' && Number.isFinite(Number(input)) && Number(input) >= 0 ? Number(input) : null;
  const cost = optionalValue(pricePerMetre), water = optionalValue(waterPerPoint);
  const kind = IRRIGATION_METHODS[plan?.method || method].kind;
  const sketchColors = {
    drip: { color: '#38bdf8', point: '#7dd3fc' },
    subsurface: { color: '#c084fc', point: '#e9d5ff', dashArray: '6 7' },
    furrow: { color: '#fbbf24', point: '#fde68a' },
    sprinkler: { color: '#38bdf8', point: '#7dd3fc' },
    basin: { color: '#fbbf24', point: '#bef264' },
  };
  const sketchStyle = sketchColors[plan?.method || method];
  return <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20">
    <section className="bg-[#e8f1e8] px-4 pb-14 pt-12 sm:px-6 sm:pb-20 sm:pt-16"><div className="mx-auto max-w-7xl"><p className="mb-4 text-xs font-bold uppercase tracking-[0.18em] text-emerald-700">Map-based irrigation planning</p><h1 className="max-w-3xl text-4xl font-extrabold leading-[1.08] tracking-tight text-emerald-950 sm:text-5xl">Explore irrigation options for your field.</h1><p className="mt-5 max-w-2xl text-base leading-relaxed text-emerald-900/70">Draw or import a boundary and compare illustrative layouts in 2D and 3D.</p></div></section>
    <main className="relative z-10 mx-auto -mt-7 max-w-7xl space-y-6 px-4 pb-20 sm:px-6">
      <div className="rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm leading-relaxed text-amber-950"><TriangleAlert size={17} className="mr-2 inline" />This tool makes conceptual sketches, not engineered designs or crop-specific irrigation advice. Check water supply, pressure, terrain and equipment with a qualified irrigation specialist before installing anything.</div>
      <section className="rounded-3xl border border-emerald-900/10 bg-white p-5 shadow-xl shadow-emerald-950/5 sm:p-8">
        <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">01 / Field and water source</p><h2 className="mt-2 text-2xl font-bold text-slate-900">Locate your field</h2><p className="mt-2 text-sm text-slate-500">Click corners in order, drag them to adjust, and optionally mark a water source.</p></div><Link to="/farm-twin" className="text-sm font-semibold text-emerald-700 underline">Open Farm Twin</Link></div>
        {initialBoundary.length > 0 && <p className="mt-3 text-xs text-emerald-700">Boundary transferred from Farm Twin. Changes here do not alter the original plan.</p>}
        <FarmMapSearch onSelect={setCenter} />
        <div className="mt-4 flex flex-wrap items-center gap-2">
          {['satellite', 'street'].map(style => <button key={style} type="button" aria-pressed={mapStyle === style} onClick={() => { setMapStyle(style); setMapError(''); }} className={`rounded-lg px-3 py-2 text-xs font-semibold ${mapStyle === style ? 'bg-emerald-800 text-white' : 'bg-slate-100 text-slate-700'}`}>{style === 'satellite' ? 'Satellite' : 'Street map'}</button>)}
          <button type="button" onClick={locate} className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-700"><LocateFixed size={14} className="mr-1 inline" /> My location</button>
          <button type="button" disabled={!boundary.length} onClick={() => setFitRequest(n => n + 1)} className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold disabled:opacity-40">Fit field</button>
          <label className="cursor-pointer rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-700">Import GeoJSON<input type="file" accept=".geojson,.json,application/geo+json,application/json" className="sr-only" onChange={importBoundary} /></label>
        </div>
        <div className="mt-3 flex flex-wrap gap-2" aria-label="Map editing mode">
          {[['boundary', 'Add corners'], ['source', 'Mark water source'], ['view', 'Move / zoom']].map(([value, label]) => <button key={value} type="button" aria-pressed={mode === value} onClick={() => setMode(value)} className={`rounded-lg px-3 py-2 text-xs font-semibold ${mode === value ? 'bg-emerald-100 text-emerald-900 ring-1 ring-emerald-300' : 'bg-slate-50 text-slate-600'}`}>{label}</button>)}
          <button type="button" disabled={!boundary.length} onClick={() => { updateBoundary(boundary.slice(0, -1)); setMode('boundary'); }} className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold disabled:opacity-40"><Undo2 size={14} className="mr-1 inline" /> Undo</button>
          <button type="button" disabled={!boundary.length} onClick={() => { updateBoundary([]); setMode('boundary'); }} className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold disabled:opacity-40"><RotateCcw size={14} className="mr-1 inline" /> Clear</button>
        </div>
        <div className="relative z-0 mt-3 overflow-hidden rounded-2xl border border-slate-200"><MapContainer center={initialBoundary[0] || [20.5937, 78.9629]} zoom={initialBoundary.length ? 16 : 5} maxZoom={22} scrollWheelZoom className="h-[380px] w-full" style={{ background: '#e8f1e8' }}>
          {mapStyle === 'satellite' ? <TileLayer key="sat" attribution='Tiles &copy; Esri &mdash; Esri, Maxar, Earthstar Geographics, and the GIS User Community' url={import.meta.env.VITE_FARM_SATELLITE_TILE_URL || 'https://services.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}'} maxZoom={22} maxNativeZoom={17} eventHandlers={{ tileerror: () => setMapError('Some satellite tiles failed to load. Try the street map.') }} /> : <TileLayer key="street" attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors' url="https://tile.openstreetmap.org/{z}/{x}/{y}.png" maxZoom={22} maxNativeZoom={19} eventHandlers={{ tileerror: () => setMapError('Some street map tiles failed to load.') }} />}
          <MapClicks onClick={onMapClick} /><NavigateMap center={center} boundary={boundary} fitRequest={fitRequest} />
          {boundary.length >= 3 && <Polygon positions={boundary} pathOptions={{ color: validation ? '#dc2626' : '#10b981', fillOpacity: 0.12 }} />}
          {boundary.length === 2 && <Polyline positions={boundary} pathOptions={{ color: '#10b981' }} />}
          {boundary.map((p, i) => <Marker key={i} position={p} icon={markerIcon(i + 1)} draggable title={`Drag corner ${i + 1}`} eventHandlers={{ dragend: e => { const { lat, lng } = e.target.getLatLng(); updateBoundary(boundary.map((value, index) => index === i ? [lat, lng] : value)); } }} />)}
          {waterSource && <CircleMarker center={waterSource} radius={8} pathOptions={{ color: '#fff', weight: 2, fillColor: '#2563eb', fillOpacity: 1 }} />}
          {plan?.lines.slice(0, 1000).map(([a, b], i) => <Polyline key={`line${i}`} positions={[[a.coordinates[1], a.coordinates[0]], [b.coordinates[1], b.coordinates[0]]]} pathOptions={{ color: sketchStyle.color, dashArray: sketchStyle.dashArray, weight: plan.method === 'furrow' ? 5 : 3, interactive: false }} />)}
          {plan?.plants.slice(0, 1000).map((p, i) => <CircleMarker key={`point${i}`} center={[p.coordinates[1], p.coordinates[0]]} radius={3} pathOptions={{ color: '#164e63', weight: 1, fillColor: sketchStyle.point, fillOpacity: 1, interactive: false }} />)}
          {plan && kind === 'circles' && plan.plants.slice(0, 200).map((p, i) => <Circle key={`radius${i}`} center={[p.coordinates[1], p.coordinates[0]]} radius={plan.radius} pathOptions={{ color: sketchStyle.color, weight: plan.method === 'basin' ? 3 : 1, fillColor: sketchStyle.color, fillOpacity: 0.06, interactive: false }} />)}
        </MapContainer></div>
        <p className="mt-3 text-xs text-slate-500"><MapPin size={13} className="mr-1 inline" />{boundary.length} corners · {mode === 'boundary' ? 'Click map to add corners.' : mode === 'source' ? 'Click map to mark the water source.' : 'Map clicks will not add points.'} {waterSource ? `${sourceType} marked (not connected to the sketch).` : 'Water source not marked.'}</p>
        {mapError && <p role="status" className="mt-2 text-xs text-amber-800">{mapError}</p>}{boundary.length > 0 && validation && <p role="status" className="mt-2 text-xs text-red-700">{validation}</p>}
      </section>
      <section className="rounded-3xl border border-emerald-900/10 bg-white p-5 shadow-sm sm:p-8"><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">02 / Compare irrigation methods</p><h2 className="mt-2 text-2xl font-bold text-slate-900">Choose a method</h2><p className="mt-2 text-sm text-slate-500">Generate a sketch, then switch methods to update it immediately. Spacing and radius are user inputs, not recommendations.</p>
        <form onSubmit={generate} className="mt-5 space-y-5"><div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">{Object.entries(IRRIGATION_METHODS).map(([key, option]) => <button key={key} type="button" aria-pressed={method === key} onClick={() => chooseMethod(key)} className={`rounded-xl border p-4 text-left transition ${method === key ? 'border-emerald-600 bg-emerald-50' : 'border-slate-200 hover:border-emerald-300'}`}><span className="block text-sm font-bold text-slate-900">{option.label}</span><span className="mt-1 block text-xs leading-relaxed text-slate-500">{option.description}</span></button>)}</div>
          <p className="text-xs text-slate-500">Centre pivot and contour-based layouts are not yet available.</p>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <label className="text-xs font-semibold text-slate-600">Crop (optional)<input value={crop} onChange={e => setCrop(e.target.value)} placeholder="e.g. Mango" className={inputStyle} /></label>
            <label className="text-xs font-semibold text-slate-600">Water source<select value={sourceType} onChange={e => setSourceType(e.target.value)} className={inputStyle}><option>Borewell</option><option>Pond</option><option>Water tank</option><option>Other</option></select></label>
            {[[pointSpacing, setPointSpacing, 'Point spacing (m)', '0.1'], [rowSpacing, setRowSpacing, 'Row spacing (m)', '0.1'], [setback, setSetback, 'Boundary setback (m)', '0'], [radius, setRadius, 'Illustrative circle radius (m)', '0.1']].map(([value, setter, label, min]) => <label key={label} className="text-xs font-semibold text-slate-600">{label}<input type="number" min={min} step="any" required value={value} onChange={e => changeParameter(setter, e.target.value)} className={inputStyle} /></label>)}
            <label className="text-xs font-semibold text-slate-600">Price per line metre (₹, optional)<input type="number" min="0" step="any" value={pricePerMetre} onChange={e => setPricePerMetre(e.target.value)} placeholder="Enter an estimate" className={inputStyle} /></label>
            <label className="text-xs font-semibold text-slate-600">Water per point / day (L, optional)<input type="number" min="0" step="any" value={waterPerPoint} onChange={e => setWaterPerPoint(e.target.value)} placeholder="Enter your own value" className={inputStyle} /></label>
          </div>
          <button type="submit" className="inline-flex items-center gap-2 rounded-xl bg-emerald-800 px-5 py-3 text-sm font-bold text-white hover:bg-emerald-900"><Droplets size={17} /> Generate illustrative sketch</button>
        </form>
        {error && <p role="alert" className="mt-4 rounded-xl bg-amber-50 p-3 text-sm text-amber-900">{error}</p>}
      </section>
      {plan && <section className="rounded-3xl border border-emerald-900/10 bg-white p-5 shadow-sm sm:p-8"><div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">03 / Irrigation sketch</p><h2 className="mt-2 text-2xl font-bold text-slate-900">{IRRIGATION_METHODS[plan.method].label}</h2><p className="mt-2 text-sm text-slate-500">Illustrative positions and {kind === 'lines' ? 'row segments' : 'circles'}; not an equipment or hydraulic design.</p></div><div className="flex flex-wrap gap-2"><button onClick={exportGeoJSON} className="rounded-xl border border-emerald-200 px-4 py-2 text-sm font-semibold text-emerald-800"><ArrowDownToLine size={16} className="mr-1 inline" /> GeoJSON</button><button onClick={exportPDF} className="rounded-xl border border-emerald-200 px-4 py-2 text-sm font-semibold text-emerald-800"><ArrowDownToLine size={16} className="mr-1 inline" /> PDF</button></div></div>
        <div className="my-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">{[['Field area', `${number(plan.area)} m²`, `${number(plan.area / 4046.8564224, 2)} acres`], ['Illustrative points', number(plan.plants.length, 0), 'Based on entered grid spacing'], ['Row segments', kind === 'lines' ? `${number(plan.lineLength)} m` : 'Not calculated', kind === 'lines' ? 'Segments only; excludes mainline' : 'Circles are not a pipe layout'], ['Input-based water total', water !== null ? `${number(water * plan.plants.length)} L/day` : 'Not entered', 'Your value × illustrative points']].map(([label,value,note]) => <div key={label} className="rounded-2xl bg-emerald-50 p-4"><p className="text-xs font-semibold text-emerald-700">{label}</p><p className="mt-2 text-xl font-bold text-emerald-950">{value}</p><p className="mt-1 text-xs text-emerald-800/70">{note}</p></div>)}</div>
        {cost !== null && kind === 'lines' && <p className="mb-4 text-sm text-slate-600">Illustrative row-segment material cost: <strong>₹{number(cost * plan.lineLength)}</strong> (entered price × segment length only; excludes mainline, equipment and labor).</p>}
        <PreviewBoundary><Suspense fallback={<div className="grid h-80 place-items-center rounded-2xl bg-slate-50 text-sm text-slate-500">Loading 3D preview…</div>}><FarmPreview layout={plan} terrain={terrain} irrigation={plan} /></Suspense></PreviewBoundary>
        <p className="mt-3 text-xs leading-relaxed text-slate-500">Drag to rotate; scroll or pinch to zoom. The field is flat and the water source is not connected. {kind === 'circles' ? 'Circles show the entered radius, not verified coverage, and may extend beyond the boundary. Up to 200 circles are displayed.' : 'Row segments do not include a mainline, pipe sizing, flow or pressure.'} Up to 1,000 points and segments are drawn on the map; up to 1,000 points are shown in 3D.</p>
        <div className="mt-5 flex flex-wrap items-center gap-3"><button type="button" onClick={loadTerrain} disabled={loadingTerrain} className="inline-flex items-center gap-2 rounded-xl bg-emerald-800 px-4 py-2.5 text-sm font-bold text-white disabled:opacity-50"><Compass size={16} />{loadingTerrain ? 'Loading elevation…' : 'Load elevation samples'}</button><span role="status" className="text-xs text-slate-500">{terrainStatus}</span></div>
        {terrain && <p className="mt-3 text-sm text-slate-600">Elevation sample: {number(Math.min(...terrain))}–{number(Math.max(...terrain))} m. The separate wireframe shows coarse 90 m SRTM samples with 2× vertical exaggeration; they do not affect this sketch. <a href="https://www.opentopodata.org/datasets/srtm/" target="_blank" rel="noreferrer" className="text-emerald-700 underline">Source</a>.</p>}
        <p className="mt-5 text-xs leading-relaxed text-slate-500">Actual soil infiltration, slope, available water, pump capacity and pressure have not been assessed. No flow, coverage, irrigation schedule, or crop water requirement is calculated. Loading elevation sends sampled coordinates to Open Topo Data.</p>
      </section>}
    </main>
  </div>;
}
