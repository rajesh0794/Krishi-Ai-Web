export const SOIL_CROP_IDEAS = {
  'Red soil': ['Groundnut', 'Millets', 'Pulses', 'Maize'],
  'Black soil': ['Cotton', 'Soybean', 'Sorghum', 'Chickpea'],
  'Sandy soil': ['Watermelon', 'Groundnut', 'Pearl millet'],
  'Clay soil': ['Paddy', 'Wheat', 'Sugarcane'],
  'Loamy soil': ['Tomato', 'Vegetables', 'Maize', 'Pulses'],
  'Alluvial soil': ['Rice', 'Wheat', 'Sugarcane', 'Mustard'],
};

export function estimateProfit(row) {
  const fields = ['area', 'yieldPerAcre', 'price', 'costPerAcre'];
  if (fields.some(key => String(row[key] ?? '').trim() === '')) return null;
  const [area, yieldPerAcre, price, costPerAcre] = fields.map(key => Number(row[key]));
  if (![area, yieldPerAcre, price, costPerAcre].every(Number.isFinite) || area <= 0 || yieldPerAcre < 0 || price < 0 || costPerAcre < 0) return null;
  const revenue = area * yieldPerAcre * price;
  const cost = area * costPerAcre;
  const profit = revenue - cost;
  if (![revenue, cost, profit].every(Number.isFinite)) return null;
  return { revenue, cost, profit, roi: cost > 0 && Number.isFinite(profit / cost * 100) ? profit / cost * 100 : null };
}
