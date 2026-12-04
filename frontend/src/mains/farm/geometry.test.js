import test from 'node:test';
import assert from 'node:assert/strict';
import { createAcreagePreview, estimateCapacity, generateLayout, validateBoundary } from './geometry.js';

test('acreage preview shows the chosen count without inventing GPS coordinates', () => {
  const view = createAcreagePreview(1, 145);
  assert.equal(view.plants.length, 145);
  assert.ok(Math.abs(view.area - 4046.8564224) < 0.001);
  assert.ok(view.plants.every(point => !('coordinates' in point)));
  assert.equal(createAcreagePreview(1, 10000).plants.length, 1000);
  assert.equal(createAcreagePreview(0, 1), null);
  assert.equal(createAcreagePreview(1, 0).plants.length, 0);
});

test('estimates planting capacity from acres, usable percentage and spacing', () => {
  const estimate = estimateCapacity(1, 90, 5, 5);
  assert.equal(estimate.capacity, 145);
  assert.ok(Math.abs(estimate.usableArea - 3642.17) < 0.01);
  assert.equal(estimateCapacity(1, 101, 5, 5), null);
  assert.equal(estimateCapacity(1, 90, 0, 5), null);
});

// Approximately 100 m square near the equator.
const square = [[0, 0], [0, 0.0008993], [0.0008993, 0.0008993], [0.0008993, 0]];
test('plans a bounded square with expected area and regularly spaced plants', () => {
  assert.equal(validateBoundary(square), '');
  const layout = generateLayout(square, 10, 10, 0, 0, 0);
  assert.ok(Math.abs(layout.area - 10000) < 30);
  assert.equal(layout.plants.length, 100);
  for (const p of layout.plants) {
    assert.ok(p.coordinates[0] > 0 && p.coordinates[0] < 0.0008993);
    assert.ok(p.coordinates[1] > 0 && p.coordinates[1] < 0.0008993);
  }
});
test('respects a central strip and setback when calculating planting positions', () => {
  const full = generateLayout(square, 10, 10, 0, 0, 0);
  const restricted = generateLayout(square, 10, 10, 10, 20, 0);
  assert.ok(restricted.plants.length > 0 && restricted.plants.length < full.plants.length);
  assert.ok(restricted.plants.every(p => Math.abs(p.x) >= 10));
});
test('rejects self-crossing and too-small boundaries', () => {
  assert.match(validateBoundary([square[0], square[2], square[1], square[3]]), /cross/);
  assert.match(validateBoundary(square.slice(0, 2)), /three/);
});
test('guards against impractically dense layouts', () => {
  assert.throws(() => generateLayout(square, 0.01, 0.01, 0, 0, 0), /too many/);
});
