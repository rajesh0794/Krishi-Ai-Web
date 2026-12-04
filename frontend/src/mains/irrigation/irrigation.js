import { generateLayout, isSegmentInsidePolygon, validateBoundary } from '../farm/geometry.js';

export const IRRIGATION_METHODS = {
  drip: { label: 'Drip irrigation', description: 'Illustrate drip points and lateral lines along rows.', kind: 'lines' },
  subsurface: { label: 'Subsurface drip', description: 'Illustrate buried lateral rows. Burial depth is not calculated.', kind: 'lines' },
  furrow: { label: 'Furrow irrigation', description: 'Illustrate channels along rows. Terrain and flow are not calculated.', kind: 'lines' },
  sprinkler: { label: 'Sprinkler irrigation', description: 'Illustrate sprinkler locations and approximate circle sizes.', kind: 'circles' },
  basin: { label: 'Basin irrigation', description: 'Illustrate basins around planting locations.', kind: 'circles' },
};

export function parseGeoJSONBoundary(file) {
  let geo;
  try { geo = JSON.parse(file); } catch { throw new Error('This file is not valid GeoJSON.'); }
  if (!geo || typeof geo !== 'object') throw new Error('Choose a GeoJSON Polygon.');
  const polygon = geo.type === 'FeatureCollection' ? (Array.isArray(geo.features) ? geo.features.find(item => item?.geometry?.type === 'Polygon')?.geometry : null) : geo.type === 'Feature' ? geo.geometry : geo;
  const ring = polygon?.type === 'Polygon' && polygon.coordinates?.[0];
  if (!Array.isArray(ring) || polygon.coordinates.length !== 1 || ring.length < 4 || ring.length > 2001 || ring.some(p => !Array.isArray(p) || p.length < 2 || !Number.isFinite(p[0]) || !Number.isFinite(p[1]))) throw new Error('Choose a GeoJSON Polygon with one boundary and up to 2,000 points.');
  if (ring[0][0] !== ring[ring.length - 1][0] || ring[0][1] !== ring[ring.length - 1][1]) throw new Error('The GeoJSON boundary must be closed.');
  const result = ring.slice(0, -1).map(([lng, lat]) => [lat, lng]);
  const error = validateBoundary(result);
  if (error) throw new Error(error);
  return result;
}

export function buildIrrigationSketch(boundary, method, pointSpacing, rowSpacing, setback, radius) {
  const problem = validateBoundary(boundary);
  if (problem) throw new Error(problem);
  if (!Object.hasOwn(IRRIGATION_METHODS, method)) throw new Error('Select an irrigation method.');
  if (![pointSpacing, rowSpacing, setback, radius].every(Number.isFinite) || pointSpacing <= 0 || rowSpacing <= 0 || setback < 0 || radius <= 0) throw new Error('Enter positive spacing and radius, and a non-negative setback.');
  const layout = generateLayout(boundary, pointSpacing, rowSpacing, setback, 0, 0);
  if (layout.plants.length > 5000) throw new Error('This field has too many points to preview. Increase the spacing or draw a smaller area.');
  const lines = [];
  if (IRRIGATION_METHODS[method].kind === 'lines') {
    for (let i = 1; i < layout.plants.length; i++) {
      const a = layout.plants[i - 1], b = layout.plants[i];
      if (a.row === b.row && Math.hypot(b.x - a.x, b.y - a.y) <= pointSpacing * 1.01 && isSegmentInsidePolygon(a, b, layout.projection.points)) lines.push([a, b]);
    }
  }
  return { ...layout, method, radius, lines, lineLength: lines.reduce((sum, [a, b]) => sum + Math.hypot(b.x - a.x, b.y - a.y), 0) };
}
