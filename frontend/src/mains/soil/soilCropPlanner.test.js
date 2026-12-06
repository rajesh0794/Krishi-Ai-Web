import test from 'node:test';
import assert from 'node:assert/strict';
import { estimateProfit } from './soilCropPlanner.js';

test('calculates revenue and net profit using the entered area and assumptions', () => {
  assert.deepEqual(estimateProfit({ area: '2', yieldPerAcre: '500', price: '65', costPerAcre: '12500' }), { revenue: 65000, cost: 25000, profit: 40000, roi: 160 });
});

test('allows loss, zero yield and zero price but does not divide by zero cost', () => {
  assert.deepEqual(estimateProfit({ area: '1', yieldPerAcre: '0', price: '0', costPerAcre: '10' }), { revenue: 0, cost: 10, profit: -10, roi: -100 });
  assert.equal(estimateProfit({ area: '1', yieldPerAcre: '1', price: '1', costPerAcre: '0' }).roi, null);
});

test('rejects missing, negative, non-finite or zero-area inputs', () => {
  for (const area of ['', '0', '-1', 'Infinity']) assert.equal(estimateProfit({ area, yieldPerAcre: '1', price: '1', costPerAcre: '1' }), null);
  assert.equal(estimateProfit({ area: '1', yieldPerAcre: '-1', price: '1', costPerAcre: '1' }), null);
});
