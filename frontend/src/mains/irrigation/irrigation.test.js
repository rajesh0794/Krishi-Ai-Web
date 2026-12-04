import test from 'node:test';
import assert from 'node:assert/strict';
import { buildIrrigationSketch, parseGeoJSONBoundary } from './irrigation.js';
import { isSegmentInsidePolygon } from '../farm/geometry.js';

const square = [[0, 0], [0, 0.0008993], [0.0008993, 0.0008993], [0.0008993, 0]];
test('drip sketch produces in-field row segments and a consistent length', () => {
  const plan = buildIrrigationSketch(square, 'drip', 10, 10, 0, 2);
  assert.equal(plan.plants.length, 100);
  assert.equal(plan.lines.length, 90);
  assert.ok(Math.abs(plan.lineLength - 900) < 0.01);
  assert.ok(plan.lines.every(([a, b]) => isSegmentInsidePolygon(a, b, plan.projection.points)));
});
test('sprinkler sketch generates point locations rather than fabricated pipes', () => {
  const plan = buildIrrigationSketch(square, 'sprinkler', 10, 10, 0, 3);
  assert.equal(plan.plants.length, 100);
  assert.equal(plan.lines.length, 0);
  assert.equal(plan.radius, 3);
});
test('rejects invalid boundaries, methods and spacing', () => {
  assert.throws(() => buildIrrigationSketch(square.slice(0, 2), 'drip', 10, 10, 0, 2), /three/);
  assert.throws(() => buildIrrigationSketch(square, 'unknown', 10, 10, 0, 2), /method/);
  assert.throws(() => buildIrrigationSketch(square, 'drip', 0, 10, 0, 2), /spacing/);
});
test('does not draw a segment through a concave boundary', () => {
  const polygon = [{ x: 0, y: 0 }, { x: 6, y: 0 }, { x: 6, y: 6 }, { x: 4, y: 6 }, { x: 4, y: 2 }, { x: 2, y: 2 }, { x: 2, y: 6 }, { x: 0, y: 6 }];
  assert.equal(isSegmentInsidePolygon({ x: 1, y: 5 }, { x: 5, y: 5 }, polygon), false);
  assert.equal(isSegmentInsidePolygon({ x: 1, y: 1 }, { x: 5, y: 1 }, polygon), true);
});
test('imports a farm-twin GeoJSON boundary with longitude-latitude order', () => {
  const ring = [...square, square[0]].map(([lat, lng]) => [lng, lat]);
  const feature = { type: 'FeatureCollection', features: [{ type: 'Feature', geometry: { type: 'Polygon', coordinates: [ring] } }] };
  assert.deepEqual(parseGeoJSONBoundary(JSON.stringify(feature)), square);
  assert.throws(() => parseGeoJSONBoundary('{'), /valid GeoJSON/);
});
