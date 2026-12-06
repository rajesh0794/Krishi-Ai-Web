import React, { Suspense, lazy, useMemo, useRef, useState } from 'react';
import { MapContainer, TileLayer, Polygon, Polyline, CircleMarker, Marker, useMap, useMapEvents } from 'react-leaflet';
import { divIcon } from 'leaflet';
import { jsPDF } from 'jspdf';
import { Link, useLocation } from 'react-router-dom';
import { ArrowDownToLine, Compass, LocateFixed, MapPin, RotateCcw, Sprout, TriangleAlert, Undo2 } from 'lucide-react';
import 'leaflet/dist/leaflet.css';
import './farm-map.css';
import { createAcreagePreview, estimateCapacity, generateLayout, polygonArea, projectBoundary, unproject, validateBoundary } from './geometry';
import FarmMapSearch from './FarmMapSearch';
import PreviewBoundary from './PreviewBoundary';

const FarmPreview = lazy(() => import('./FarmPreview'));
const defaults = { Mango: 5, Coconut: 7.5, Banana: 2, Guava: 4, Custom: 3 };
const numberFormat = (value, max = 2) => Number(value).toLocaleString('en-IN', { maximumFractionDigits: max });
const inputClass = 'mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100';
function MapEvents({ onPoint }) { useMapEvents({ click: event => onPoint([event.latlng.lat, event.latlng.lng]) }); return null; }
function Recenter({ center }) { const map = useMap(); React.useEffect(() => { if (center) map.flyTo(center.slice(0, 2), center[2] || 17); }, [center, map]); return null; }
function FitField({ points, request }) {
  const map = useMap();
  React.useEffect(() => { if (request && points.length) map.fitBounds(points, { padding: [40, 40], maxZoom: 20 }); }, [request, map]);
  return null;
}
function cornerIcon(number) {
  return divIcon({ className: 'farm-corner-icon', html: `<span>${number}</span>`, iconSize: [28, 28], iconAnchor: [14, 14] });
}

export default function FarmTwin() {
  const location = useLocation();
  const [points, setPoints] = useState([]);
  const [center, setCenter] = useState(null);
  const [mapStyle, setMapStyle] = useState('satellite');
  const [mapError, setMapError] = useState('');
  const [drawing, setDrawing] = useState(true);
  const [fitRequest, setFitRequest] = useState(0);
  const [crop, setCrop] = useState('Mango');
  const [spacing, setSpacing] = useState('5');
  const [rowSpacing, setRowSpacing] = useState('5');
  const [buffer, setBuffer] = useState('1');
  const [pathWidth, setPathWidth] = useState('0');
  const [angle, setAngle] = useState('0');
  const [cost, setCost] = useState('0');
  const [acres, setAcres] = useState('');
  const [usablePercent, setUsablePercent] = useState('90');
  const [targetPlants, setTargetPlants] = useState('');
  const [viewMode, setViewMode] = useState('map');
  const [layout, setLayout] = useState(null);
  const [terrain, setTerrain] = useState(null);
  const [terrainStatus, setTerrainStatus] = useState('');
  const [loadingTerrain, setLoadingTerrain] = useState(false);
  const [error, setError] = useState('');
  const terrainRequest = useRef(0);
  React.useEffect(() => {
    if (location.hash === '#plantation') document.getElementById('plantation')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }, [location.hash]);
  const validation = useMemo(() => validateBoundary(points), [points]);
  const mappedAcres = useMemo(() => validation ? null : polygonArea(projectBoundary(points).points) / 4046.8564224, [points, validation]);
  const estimate = [acres, usablePercent, spacing, rowSpacing].every(value => String(value).trim() !== '')
    ? estimateCapacity(Number(acres), Number(usablePercent), Number(spacing), Number(rowSpacing)) : null;
  const target = targetPlants.trim() !== '' && Number.isSafeInteger(Number(targetPlants)) && Number(targetPlants) > 0 ? Number(targetPlants) : null;
  const targetValid = targetPlants.trim() === '' || (target !== null && estimate && target <= estimate.capacity);
  const estimatedCount = estimate && targetValid ? (target ?? estimate.capacity) : null;
  const estimatePreview = useMemo(() => estimatedCount === null ? null : createAcreagePreview(Number(acres), estimatedCount), [acres, estimatedCount]);
  const activeView = layout && (viewMode === 'map' || !estimatePreview) ? 'map' : estimatePreview ? 'estimate' : null;
  const previewLayout = activeView === 'map' ? layout : estimatePreview;
  const previewCount = activeView === 'map' ? layout?.plants.length : estimatedCount;
  const displayCost = cost.trim() !== '' && Number.isFinite(Number(cost)) && Number(cost) >= 0 ? Number(cost) : null;
  const changeBoundary = next => { terrainRequest.current += 1; setPoints(next); setLayout(null); setTerrain(null); setLoadingTerrain(false); setTerrainStatus(''); setError(''); };
  const resetPlan = () => { setLayout(null); setTerrain(null); terrainRequest.current += 1; setLoadingTerrain(false); setTerrainStatus(''); setError(''); };
  const locate = () => {
    if (!navigator.geolocation) { setError('Your browser does not support location. Pan and zoom the map instead.'); return; }
    navigator.geolocation.getCurrentPosition(({ coords }) => { setCenter([coords.latitude, coords.longitude]); setError(''); }, () => setError('Location unavailable. Allow location access or find the field on the map.'), { timeout: 10000 });
  };
  const plan = event => {
    event.preventDefault();
    if (validation) { setError(validation); return; }
    const values = [spacing, rowSpacing, buffer, pathWidth, angle, cost].map(Number);
    if ([spacing, rowSpacing, buffer, pathWidth, angle, cost].some(v => String(v).trim() === '') || values.some(v => !Number.isFinite(v)) || values[0] <= 0 || values[1] <= 0 || values[2] < 0 || values[3] < 0 || values[5] < 0 || Math.abs(values[4]) > 360) { setError('Enter positive plant and row spacing, non-negative buffer, pathway and cost, and an angle between -360 and 360 degrees.'); return; }
    try { setLayout(generateLayout(points, ...values.slice(0, 5))); setViewMode('map'); setDrawing(false); setError(''); } catch (err) { setError(err.message); }
  };
  const loadTerrain = async () => {
    if (!layout) return;
    const request = ++terrainRequest.current;
    setLoadingTerrain(true); setTerrain(null); setTerrainStatus('');
    const { bounds, projection } = layout;
    const coords = [];
    for (let row = 0; row < 5; row++) for (let col = 0; col < 5; col++) {
      const p = { x: bounds.minX + (bounds.maxX - bounds.minX) * col / 4, y: bounds.minY + (bounds.maxY - bounds.minY) * row / 4 };
      const [lng, lat] = unproject(p, projection); coords.push(`${lat.toFixed(6)},${lng.toFixed(6)}`);
    }
    try {
      const url = new URL('https://api.opentopodata.org/v1/srtm90m');
      url.searchParams.set('locations', coords.join('|'));
      const response = await fetch(url);
      if (!response.ok) throw new Error('Elevation service unavailable.');
      const data = await response.json();
      if (data.status !== 'OK' || !Array.isArray(data.results) || data.results.length !== 25 || data.results.some(p => typeof p.elevation !== 'number' || !Number.isFinite(p.elevation))) throw new Error('Elevation data is not available for every sample in this area.');
      if (request !== terrainRequest.current) return;
      setTerrain(data.results.map(p => p.elevation)); setTerrainStatus('SRTM 90 m elevation samples loaded.');
    } catch (err) { if (request === terrainRequest.current) setTerrainStatus(err.message || 'Elevation data could not be loaded.'); }
    finally { if (request === terrainRequest.current) setLoadingTerrain(false); }
  };
  const exportGeoJSON = () => {
    const ring = [...points, points[0]].map(([lat, lng]) => [lng, lat]);
    const data = { type: 'FeatureCollection', features: [{ type: 'Feature', properties: { type: 'boundary', area_m2: layout.area, crop, plant_spacing_m: Number(spacing), row_spacing_m: Number(rowSpacing), setback_m: Number(buffer), central_strip_m: Number(pathWidth), row_angle_degrees: Number(angle) }, geometry: { type: 'Polygon', coordinates: [ring] } }, ...layout.plants.map((p, i) => ({ type: 'Feature', properties: { type: 'plant', number: i + 1, crop, row: p.row + 1 }, geometry: { type: 'Point', coordinates: p.coordinates } }))] };
    const url = URL.createObjectURL(new Blob([JSON.stringify(data)], { type: 'application/geo+json' }));
    const a = document.createElement('a'); a.href = url; a.download = 'farm-plan.geojson'; a.click(); setTimeout(() => URL.revokeObjectURL(url), 1000);
  };
  const exportPDF = () => {
    const doc = new jsPDF();
    const lines = ['Digital farm plan - preliminary estimate', '', `Crop: ${crop}`, `Field area: ${layout.area.toFixed(1)} m2 (${(layout.area / 4046.8564224).toFixed(2)} acres)`, `Plant spacing: ${spacing} m; row spacing: ${rowSpacing} m`, `Edge setback: ${buffer} m; central access strip: ${pathWidth} m`, `Row angle: ${angle} degrees`, `Estimated planting positions: ${layout.plants.length}`, `Estimated plant cost: INR ${(layout.plants.length * Number(cost)).toFixed(2)}`, '', 'This is a geometric estimate, not a surveyed plan. Check spacing, boundaries,', 'access, irrigation and local conditions with an agricultural professional.', 'Download GeoJSON for boundary and plant coordinates.'];
    doc.setFontSize(13); doc.text(lines, 15, 20); doc.save('farm-plan.pdf');
  };
  return <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20">
    <section className="bg-[#e8f1e8] px-4 pb-14 pt-12 sm:px-6 sm:pb-20 sm:pt-16"><div className="mx-auto max-w-7xl"><p className="mb-4 text-xs font-bold uppercase tracking-[0.18em] text-emerald-700">Digital farm twin & plantation planning</p><h1 className="max-w-3xl text-4xl font-extrabold leading-[1.08] tracking-tight text-emerald-950 sm:text-5xl">Plan your field, one plant at a time.</h1><p className="mt-5 max-w-2xl text-base leading-relaxed text-emerald-900/70">Draw a boundary, explore an optional elevation sample, and create a preliminary planting layout.</p></div></section>
    <main className="relative z-10 mx-auto -mt-7 max-w-7xl space-y-6 px-4 pb-20 sm:px-6">
      <section className="rounded-3xl border border-emerald-900/10 bg-white p-5 shadow-xl shadow-emerald-950/5 sm:p-8">
        <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">01 / Field boundary</p><h2 className="mt-2 text-2xl font-bold text-slate-900">Mark your field</h2><p className="mt-2 text-sm text-slate-500">Click the field corners in order. Drag numbered corners to correct the sides, then finish marking.</p></div><div className="flex flex-wrap gap-2"><button type="button" onClick={locate} className="inline-flex items-center gap-2 rounded-xl border border-emerald-200 px-3 py-2 text-sm font-semibold text-emerald-800 hover:bg-emerald-50"><LocateFixed size={16} /> My location</button><button type="button" disabled={!points.length} onClick={() => setFitRequest(n => n + 1)} className="inline-flex items-center gap-2 rounded-xl border border-slate-200 px-3 py-2 text-sm font-semibold disabled:opacity-40">Fit field</button><button type="button" disabled={!points.length} onClick={() => { changeBoundary(points.slice(0, -1)); setDrawing(true); }} className="inline-flex items-center gap-2 rounded-xl border border-slate-200 px-3 py-2 text-sm font-semibold disabled:opacity-40"><Undo2 size={16} /> Undo</button><button type="button" disabled={!points.length} onClick={() => { changeBoundary([]); setDrawing(true); }} className="inline-flex items-center gap-2 rounded-xl border border-slate-200 px-3 py-2 text-sm font-semibold disabled:opacity-40"><RotateCcw size={16} /> Clear</button></div></div>
        <FarmMapSearch onSelect={setCenter} />
        <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
          <div className="inline-flex rounded-xl border border-slate-200 bg-slate-50 p-1" aria-label="Map style">
            {['satellite', 'street'].map(style => <button key={style} type="button" aria-pressed={mapStyle === style} onClick={() => { setMapStyle(style); setMapError(''); }} className={`rounded-lg px-4 py-2 text-xs font-semibold transition ${mapStyle === style ? 'bg-white text-emerald-800 shadow-sm' : 'text-slate-500 hover:text-emerald-800'}`}>{style === 'satellite' ? 'Satellite' : 'Street map'}</button>)}
          </div>
          <span className="text-xs text-slate-500">High zoom enlarges available imagery; image detail and date vary by location.</span>
        </div>
        <div className="relative z-0 mt-3 overflow-hidden rounded-2xl border border-slate-200">
          <MapContainer center={[20.5937, 78.9629]} zoom={5} maxZoom={22} scrollWheelZoom className="h-[380px] w-full" style={{ background: '#e8f1e8' }}>
            {mapStyle === 'satellite' ? <TileLayer key="satellite" attribution='Tiles &copy; Esri &mdash; Esri, Maxar, Earthstar Geographics, and the GIS User Community' url={import.meta.env.VITE_FARM_SATELLITE_TILE_URL || 'https://services.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}'} maxZoom={22} maxNativeZoom={17} eventHandlers={{ tileerror: () => setMapError('Some satellite tiles could not load. Check your connection or switch to the street map.') }} /> : <TileLayer key="street" attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors' url="https://tile.openstreetmap.org/{z}/{x}/{y}.png" maxZoom={22} maxNativeZoom={19} eventHandlers={{ tileerror: () => setMapError('Some map tiles could not load. Check your internet connection.') }} />}
            <MapEvents onPoint={p => { if (drawing) changeBoundary([...points, p]); }} /><Recenter center={center} /><FitField points={points} request={fitRequest} />
            {points.length >= 3 && <Polygon positions={points} pathOptions={{ color: validation ? '#dc2626' : '#10b981', fillOpacity: 0.18 }} />}
            {points.length === 2 && <Polyline positions={points} pathOptions={{ color: '#10b981' }} />}
            {points.map((point, i) => <Marker key={i} position={point} icon={cornerIcon(i + 1)} draggable keyboard title={`Corner ${i + 1}: drag to adjust`} eventHandlers={{ dragend: event => { const { lat, lng } = event.target.getLatLng(); changeBoundary(points.map((p, index) => index === i ? [lat, lng] : p)); } }} />)}
            {layout?.plants.slice(0, 1000).map((p, i) => <CircleMarker key={`p${i}`} center={[p.coordinates[1], p.coordinates[0]]} radius={2} pathOptions={{ stroke: false, fillColor: '#bef264', fillOpacity: 0.95 }} />)}
          </MapContainer>
        </div>
        {mapError && <p role="status" className="mt-2 text-xs text-amber-800">{mapError}</p>}
        <div className="mt-3 flex flex-wrap items-center gap-3"><p className="text-xs text-slate-500"><MapPin size={13} className="mr-1 inline" />{points.length} boundary points · {drawing ? 'Marking mode: click the map to add corners.' : 'Marking paused: zoom or drag corners to adjust.'}{layout && layout.plants.length > 1000 ? ' · First 1,000 plants shown on map and in preview.' : ''}</p><button type="button" onClick={() => { if (drawing && validation) { setError(validation); return; } setDrawing(!drawing); setError(''); }} className="rounded-lg border border-emerald-200 px-3 py-1.5 text-xs font-semibold text-emerald-800 hover:bg-emerald-50">{drawing ? 'Finish marking' : 'Add more corners'}</button></div>
        {points.length > 0 && validation && <p role="status" className="mt-2 text-xs text-red-700">{validation}</p>}
      </section>
      <section id="plantation" className="scroll-mt-24 rounded-3xl border border-emerald-900/10 bg-white p-5 shadow-sm sm:p-8"><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">02 / Plantation layout</p><h2 className="mt-2 text-2xl font-bold text-slate-900">Set your planting preferences</h2><p className="mt-2 text-sm text-slate-500">Spacing presets are examples. Confirm spacing for your crop, variety and local conditions.</p>
        <form onSubmit={plan} className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <label className="text-xs font-semibold text-slate-600">Crop<select className={inputClass} value={crop} onChange={e => { setCrop(e.target.value); setSpacing(String(defaults[e.target.value])); setRowSpacing(String(defaults[e.target.value])); resetPlan(); }}>{Object.keys(defaults).map(name => <option key={name}>{name}</option>)}</select></label>
          {[[spacing, setSpacing, 'Plant spacing (m)', '0.1'], [rowSpacing, setRowSpacing, 'Row spacing (m)', '0.1'], [buffer, setBuffer, 'Boundary setback (m)', '0'], [pathWidth, setPathWidth, 'Central access strip (m)', '0'], [angle, setAngle, 'Row angle (degrees)', '-360'], [cost, setCost, 'Cost per plant (₹)', '0']].map(([value, setter, label, min]) => <label key={label} className="text-xs font-semibold text-slate-600">{label}<input className={inputClass} type="number" step="any" min={min} max={label.startsWith('Row angle') ? 360 : undefined} value={value} onChange={e => { setter(e.target.value); resetPlan(); }} required /></label>)}
          <button type="submit" className="inline-flex items-center justify-center gap-2 self-end rounded-xl bg-emerald-800 px-5 py-3 text-sm font-bold text-white hover:bg-emerald-900"><Sprout size={17} /> Generate layout</button>
        </form>
        {error && <p role="alert" className="mt-4 rounded-xl bg-amber-50 p-3 text-sm text-amber-900"><TriangleAlert size={16} className="mr-2 inline" />{error}</p>}
        <div className="mt-8 rounded-2xl border border-emerald-100 bg-emerald-50/50 p-5 sm:p-6">
          <div className="flex flex-wrap items-start justify-between gap-3"><div><h3 className="text-lg font-bold text-emerald-950">Estimate plants by acreage</h3><p className="mt-1 text-sm text-emerald-900/70">Enter land area and an optional planting target to see a quick estimate.</p></div>{mappedAcres !== null && <button type="button" onClick={() => setAcres(String(Number(mappedAcres.toFixed(6))))} className="rounded-lg border border-emerald-200 bg-white px-3 py-2 text-xs font-semibold text-emerald-800 hover:bg-emerald-50">Use mapped area ({numberFormat(mappedAcres, 3)} acres)</button>}</div>
          <div className="mt-4 grid gap-4 sm:grid-cols-3">
            <label className="text-xs font-semibold text-slate-600">Land area (acres)<input type="number" min="0" step="any" value={acres} onChange={event => setAcres(event.target.value)} placeholder="e.g. 1" className={inputClass} /></label>
            <label className="text-xs font-semibold text-slate-600">Usable land (%)<input type="number" min="1" max="100" step="any" value={usablePercent} onChange={event => setUsablePercent(event.target.value)} className={inputClass} /></label>
            <label className="text-xs font-semibold text-slate-600">Plants you want to plant (optional)<input type="number" min="1" step="1" value={targetPlants} onChange={event => setTargetPlants(event.target.value)} placeholder="e.g. 100" className={inputClass} /></label>
          </div>
          {estimate && <div className="mt-5 grid gap-3 sm:grid-cols-3" aria-live="polite"><div className="rounded-xl bg-white p-4"><p className="text-xs text-slate-500">Estimated capacity</p><p className="mt-1 text-xl font-bold text-emerald-900">{numberFormat(estimate.capacity, 0)} plants</p></div><div className="rounded-xl bg-white p-4"><p className="text-xs text-slate-500">Estimated usable area</p><p className="mt-1 text-xl font-bold text-emerald-900">{numberFormat(estimate.usableArea)} m²</p></div>{target !== null && <div className="rounded-xl bg-white p-4"><p className="text-xs text-slate-500">Your target</p><p className="mt-1 text-sm font-bold text-emerald-900">{target <= estimate.capacity ? `About ${numberFormat(estimate.capacity - target, 0)} positions remaining` : `About ${numberFormat(target - estimate.capacity, 0)} positions over this estimate`}</p></div>}</div>}
          {targetPlants.trim() !== '' && !targetValid && <p role="status" className="mt-3 text-xs text-amber-800">Enter a whole number within the estimated capacity to preview your target in 3D.</p>}
          <p className="mt-4 text-xs leading-relaxed text-slate-500">Acreage estimate = usable area ÷ plant spacing ÷ row spacing. It does not model the field shape, edge setback or access strip. Draw a boundary and generate a layout for a position-based count; confirm all spacing locally.</p>
        </div>
      </section>
      {activeView && <section className="rounded-3xl border border-emerald-900/10 bg-white p-5 shadow-sm sm:p-8">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">03 / Your farm plan</p><h2 className="mt-2 text-2xl font-bold text-slate-900">Explore the layout</h2></div>
          {activeView === 'map' && <div className="flex flex-wrap gap-2"><Link to="/irrigation-planner" state={{ farm: { boundary: points, crop, spacing, rowSpacing } }} className="inline-flex items-center gap-2 rounded-xl bg-emerald-800 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-900">Explore irrigation</Link><button onClick={exportGeoJSON} className="inline-flex items-center gap-2 rounded-xl border border-emerald-200 px-4 py-2 text-sm font-semibold text-emerald-800 hover:bg-emerald-50"><ArrowDownToLine size={16} /> GeoJSON</button><button onClick={exportPDF} className="inline-flex items-center gap-2 rounded-xl border border-emerald-200 px-4 py-2 text-sm font-semibold text-emerald-800 hover:bg-emerald-50"><ArrowDownToLine size={16} /> PDF</button></div>}
        </div>
        <div className="mt-5 flex flex-wrap gap-2" aria-label="Choose a 3D view">
          <button type="button" aria-pressed={activeView === 'map'} disabled={!layout} onClick={() => setViewMode('map')} className={`rounded-xl border px-4 py-2 text-sm font-semibold disabled:opacity-40 ${activeView === 'map' ? 'border-emerald-700 bg-emerald-700 text-white' : 'border-slate-200 text-slate-700 hover:bg-emerald-50'}`}>Mapped field</button>
          <button type="button" aria-pressed={activeView === 'estimate'} disabled={!estimatePreview} onClick={() => setViewMode('estimate')} className={`rounded-xl border px-4 py-2 text-sm font-semibold disabled:opacity-40 ${activeView === 'estimate' ? 'border-emerald-700 bg-emerald-700 text-white' : 'border-slate-200 text-slate-700 hover:bg-emerald-50'}`}>Acreage estimate</button>
        </div>
        <p className="mt-2 text-xs text-slate-500">{activeView === 'map' ? 'Showing the drawn field and its generated positions. Your acreage target does not change this layout.' : 'Showing an illustrative square based on the acreage and your plant target, if entered.'}</p>
        <div className="my-6 grid gap-3 sm:grid-cols-3">{[['Field area', `${numberFormat(previewLayout.area)} m?`, `${numberFormat(previewLayout.area / 4046.8564224)} acres`], [activeView === 'map' ? 'Plant positions' : 'Plants to preview', numberFormat(previewCount, 0), `${crop} ? ${activeView === 'map' ? 'mapped layout' : (target !== null ? 'your target' : 'estimated capacity')}`], ['Estimated plant cost', displayCost === null ? 'Enter a valid cost' : `?${numberFormat(previewCount * displayCost)}`, 'Plant count ? cost per plant']].map(([label, value, note]) => <div key={label} className="rounded-2xl bg-emerald-50 p-4"><p className="text-xs font-semibold text-emerald-700">{label}</p><p className="mt-2 text-xl font-bold text-emerald-950">{value}</p><p className="mt-1 text-xs text-emerald-800/70">{note}</p></div>)}</div>
        <PreviewBoundary><Suspense fallback={<div className="grid h-80 place-items-center bg-slate-50 text-sm text-slate-500">Loading 3D preview…</div>}><FarmPreview layout={previewLayout} terrain={activeView === 'map' ? terrain : null} /></Suspense></PreviewBoundary>
        <p className="mt-3 text-xs leading-relaxed text-slate-500">Drag to rotate; scroll or pinch to zoom. {activeView === 'estimate' ? 'The square and plant positions are illustrative, not a mapped or spacing-accurate layout.' : `The green field is a flat planning diagram. ${terrain ? 'The separate wireframe below it shows a 5 ? 5 elevation sample across the surrounding bounding rectangle, with 2? vertical exaggeration.' : 'Elevation has not been loaded.'}`} {previewCount > 1000 ? 'Only 1,000 plants are shown; the full count is listed above.' : ''}</p>
        {activeView === 'map' && <Link to="/soil/fertilizer#nutrient-map" state={{ farm: { boundary: points, crop } }} className="mt-3 inline-flex items-center gap-2 rounded-xl border border-emerald-200 px-4 py-2 text-sm font-semibold text-emerald-800 hover:bg-emerald-50">Map soil samples</Link>}
        {activeView === 'estimate' && <p className="mt-2 text-xs text-slate-500">To use real field coordinates, draw a boundary and generate a mapped layout. GeoJSON and elevation are available for mapped fields.</p>}
        {activeView === 'map' && <><div className="mt-5 flex flex-wrap items-center gap-3"><button onClick={loadTerrain} disabled={loadingTerrain} className="inline-flex items-center gap-2 rounded-xl bg-emerald-800 px-4 py-2.5 text-sm font-bold text-white hover:bg-emerald-900 disabled:opacity-50"><Compass size={16} />{loadingTerrain ? 'Loading elevation?' : 'Load elevation samples'}</button><span className="text-xs text-slate-500" role="status">{terrainStatus}</span></div>
        {terrain && <p className="mt-3 text-sm text-slate-600">Sampled elevation range: {numberFormat(Math.min(...terrain), 1)}?{numberFormat(Math.max(...terrain), 1)} m. <a className="text-emerald-700 underline" href="https://www.opentopodata.org/datasets/srtm/" target="_blank" rel="noreferrer">SRTM via Open Topo Data</a>, approximately 90 m resolution.</p>}</>}
        <p className="mt-5 rounded-xl bg-amber-50 p-4 text-xs leading-relaxed text-amber-900">This is a preliminary estimate, not a survey or agronomic recommendation. It does not calculate slope, drainage, irrigation, soil suitability or actual pathways. Confirm boundaries, spacing and site conditions before planting.{activeView === 'map' ? ' Loading elevation sends sampled field coordinates to Open Topo Data.' : ''}</p>
      </section>}
    </main>
  </div>;
}
