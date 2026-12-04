import { useEffect, useRef, useState } from 'react';
import { MapPin, Search } from 'lucide-react';

const GEOCODER_URL = import.meta.env.VITE_FARM_GEOCODER_URL || 'https://photon.komoot.io/api/';

export default function FarmMapSearch({ onSelect }) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);
  const controller = useRef(null);
  const cache = useRef(new Map());
  const lastRequest = useRef(0);
  useEffect(() => () => controller.current?.abort(), []);

  const submit = async (event) => {
    event.preventDefault();
    const value = query.trim();
    controller.current?.abort();
    setResults([]); setMessage(''); setLoading(false);
    if (!value) { setMessage('Enter a place name or latitude, longitude.'); return; }
    const coordinate = value.match(/^\s*([+-]?\d+(?:\.\d+)?)\s*,\s*([+-]?\d+(?:\.\d+)?)\s*$/);
    if (coordinate) {
      const lat = Number(coordinate[1]), lng = Number(coordinate[2]);
      if (Math.abs(lat) > 85 || Math.abs(lng) > 180) { setMessage('Enter a latitude between -85 and 85 and longitude between -180 and 180.'); return; }
      onSelect([lat, lng, 17]); setMessage('Map moved to the entered coordinates.'); return;
    }
    if (value.length < 3) { setMessage('Enter at least three characters for a place search.'); return; }
    const key = value.toLowerCase();
    if (cache.current.has(key)) { setResults(cache.current.get(key)); setMessage(cache.current.get(key).length ? '' : 'No places found. Try a more specific search.'); return; }
    if (Date.now() - lastRequest.current < 1000) { setMessage('Please wait a moment before searching again.'); return; }
    lastRequest.current = Date.now();
    const request = new AbortController(); controller.current = request; setLoading(true);
    try {
      const url = new URL(GEOCODER_URL);
      url.searchParams.set('q', value); url.searchParams.set('limit', '5');
      const response = await fetch(url, { signal: request.signal });
      if (!response.ok) throw new Error('Place search is temporarily unavailable. Try coordinates or My location.');
      const data = await response.json();
      if (!Array.isArray(data.features)) throw new Error('Place search returned an unexpected response.');
      const places = data.features.filter(item => item.geometry?.type === 'Point' && Array.isArray(item.geometry.coordinates) && item.geometry.coordinates.length >= 2 && item.geometry.coordinates.slice(0, 2).every(Number.isFinite) && Math.abs(item.geometry.coordinates[0]) <= 180 && Math.abs(item.geometry.coordinates[1]) <= 85).map((item) => {
        const p = item.properties || {};
        return { coords: item.geometry.coordinates, label: [...new Set([p.name, p.city, p.district, p.state, p.country].filter(Boolean))].join(', ') || 'Unnamed place', type: p.type || p.osm_value };
      });
      if (request.signal.aborted) return;
      cache.current.set(key, places); setResults(places);
      if (!places.length) setMessage('No places found. Try a more specific search.');
    } catch (err) {
      if (err.name !== 'AbortError') setMessage(err.message || 'Place search is unavailable. Try coordinates or My location.');
    } finally { if (!request.signal.aborted) setLoading(false); }
  };

  return <div className="mt-5 rounded-2xl border border-slate-200 bg-slate-50 p-3 sm:p-4">
    <form onSubmit={submit} className="flex flex-col gap-2 sm:flex-row">
      <label className="sr-only" htmlFor="farm-place-search">Search a place or enter latitude and longitude</label>
      <input id="farm-place-search" type="search" value={query} onChange={event => { setQuery(event.target.value); setResults([]); setMessage(''); controller.current?.abort(); setLoading(false); }} placeholder="Search a village, city, address or latitude, longitude" className="min-w-0 flex-1 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm text-slate-900 outline-none focus:border-emerald-500 focus:ring-4 focus:ring-emerald-100" />
      <button type="submit" disabled={loading} className="inline-flex items-center justify-center gap-2 rounded-xl bg-emerald-800 px-5 py-2.5 text-sm font-bold text-white hover:bg-emerald-900 disabled:opacity-50"><Search size={16} />{loading ? 'Searching…' : 'Search map'}</button>
    </form>
    {message && <p role="status" className="mt-2 text-xs text-slate-600">{message}</p>}
    {results.length > 0 && <ul className="mt-2 overflow-hidden rounded-xl border border-slate-200 bg-white" aria-label="Place search results">{results.map((place, i) => <li key={`${place.coords.join(',')}-${i}`}><button type="button" onClick={() => { onSelect([place.coords[1], place.coords[0], place.type === 'house' ? 17 : 14]); setQuery(place.label); setResults([]); setMessage('Map moved to the selected place. Zoom in to draw your field.'); }} className="flex w-full items-start gap-2 px-4 py-3 text-left text-sm text-slate-700 hover:bg-emerald-50 focus-visible:bg-emerald-50"><MapPin size={16} className="mt-0.5 shrink-0 text-emerald-700" />{place.label}</button></li>)}</ul>}
    <p className="mt-2 text-xs text-slate-500">Place search by <a href="https://photon.komoot.io/" target="_blank" rel="noreferrer" className="text-emerald-700 underline">Photon</a> using OpenStreetMap data. Search text is sent to the service.</p>
  </div>;
}
