export function scaleNutrientRate(area, areaUnit, rate, rateUnit) {
  if (String(area).trim() === '' || String(rate).trim() === '') return null;
  const numericArea = Number(area), numericRate = Number(rate);
  if (!Number.isFinite(numericArea) || numericArea <= 0 || !Number.isFinite(numericRate) || numericRate < 0 || !['acre', 'hectare'].includes(areaUnit) || !['acre', 'hectare'].includes(rateUnit)) return null;
  const hectares = areaUnit === 'acre' ? numericArea * 0.40468564224 : numericArea;
  const total = (rateUnit === 'acre' ? hectares / 0.40468564224 : hectares) * numericRate;
  return Number.isFinite(total) ? total : null;
}
