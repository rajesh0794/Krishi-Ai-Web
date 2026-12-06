import test from 'node:test';
import assert from 'node:assert/strict';
import { scaleNutrientRate } from './npkMath.js';

test('scales known rates between acres and hectares', () => {
  assert.equal(scaleNutrientRate('2', 'acre', '10', 'acre'), 20);
  assert.ok(Math.abs(scaleNutrientRate('1', 'acre', '100', 'hectare') - 40.468564224) < 1e-9);
  assert.ok(Math.abs(scaleNutrientRate('1', 'hectare', '10', 'acre') - 24.7105381467) < 1e-8);
});

test('rejects missing, invalid and non-finite values without inventing rates', () => {
  assert.equal(scaleNutrientRate('', 'acre', '10', 'acre'), null);
  assert.equal(scaleNutrientRate('2', 'acre', '', 'acre'), null);
  assert.equal(scaleNutrientRate('0', 'acre', '10', 'acre'), null);
  assert.equal(scaleNutrientRate('1', 'acre', '-1', 'acre'), null);
  assert.equal(scaleNutrientRate('1', 'acre', '0', 'acre'), 0);
});
