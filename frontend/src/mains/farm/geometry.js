const R = 6371008.8;
const rad = Math.PI / 180;

export function estimateCapacity(acres, usablePercent, plantSpacing, rowSpacing) {
  const values = [acres, usablePercent, plantSpacing, rowSpacing];
  if (values.some(value => !Number.isFinite(value)) || acres <= 0 || usablePercent <= 0 || usablePercent > 100 || plantSpacing <= 0 || rowSpacing <= 0) return null;
  const usableArea = acres * 4046.8564224 * usablePercent / 100;
  const capacity = Math.floor(usableArea / (plantSpacing * rowSpacing));
  if (!Number.isFinite(usableArea) || !Number.isSafeInteger(capacity)) return null;
  return { usableArea, capacity };
}

// A diagram for acreage-only planning: no geographic coordinates or real field shape.
export function createAcreagePreview(acres, plantCount) {
  if (!Number.isFinite(acres) || acres <= 0 || !Number.isSafeInteger(plantCount) || plantCount < 0) return null;
  const area = acres * 4046.8564224;
  const side = Math.sqrt(area);
  if (!Number.isFinite(side)) return null;
  const half = side / 2;
  const points = [{ x: -half, y: -half }, { x: half, y: -half }, { x: half, y: half }, { x: -half, y: half }];
  const shown = Math.min(plantCount, 1000);
  const columns = Math.max(1, Math.ceil(Math.sqrt(shown)));
  const rows = Math.max(1, Math.ceil(shown / columns));
  const plants = Array.from({ length: shown }, (_, index) => ({
    x: -half + (index % columns + 0.5) * side / columns,
    y: -half + (Math.floor(index / columns) + 0.5) * side / rows,
  }));
  return { projection: { points }, bounds: { minX: -half, maxX: half, minY: -half, maxY: half }, plants, area };
}

export function projectBoundary(points) {
  const lat0 = points.reduce((sum, p) => sum + p[0], 0) / points.length;
  const lng0 = points.reduce((sum, p) => sum + p[1], 0) / points.length;
  const cos = Math.cos(lat0 * rad);
  return { lat0, lng0, cos, points: points.map(([lat, lng]) => ({ x: (lng - lng0) * rad * R * cos, y: (lat - lat0) * rad * R })) };
}
export function unproject({ x, y }, projection) {
  return [projection.lng0 + x / (rad * R * projection.cos), projection.lat0 + y / (rad * R)];
}
export function polygonArea(points) {
  return Math.abs(points.reduce((sum, p, i) => { const q = points[(i + 1) % points.length]; return sum + p.x * q.y - q.x * p.y; }, 0)) / 2;
}
const orient = (a, b, c) => (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
function intersects(a, b, c, d) {
  const o1 = orient(a, b, c), o2 = orient(a, b, d), o3 = orient(c, d, a), o4 = orient(c, d, b);
  const on = (p, q, r) => Math.abs(orient(p, q, r)) < 1e-8 && r.x >= Math.min(p.x, q.x) - 1e-8 && r.x <= Math.max(p.x, q.x) + 1e-8 && r.y >= Math.min(p.y, q.y) - 1e-8 && r.y <= Math.max(p.y, q.y) + 1e-8;
  return (o1 * o2 < 0 && o3 * o4 < 0) || on(a, b, c) || on(a, b, d) || on(c, d, a) || on(c, d, b);
}
export function validateBoundary(points) {
  if (points.length < 3) return 'Add at least three boundary points.';
  if (points.some(([lat, lng]) => !Number.isFinite(lat) || !Number.isFinite(lng) || Math.abs(lat) > 85 || Math.abs(lng) > 180)) return 'Boundary coordinates are invalid.';
  const p = projectBoundary(points).points;
  for (let i = 0; i < p.length; i++) {
    const next = (i + 1) % p.length;
    if (Math.hypot(p[i].x - p[next].x, p[i].y - p[next].y) < 0.1) return 'Boundary points must be distinct.';
    for (let j = i + 1; j < p.length; j++) {
      const jnext = (j + 1) % p.length;
      if (i === j || next === j || jnext === i) continue;
      if (intersects(p[i], p[next], p[j], p[jnext])) return 'Boundary edges cross. Undo points and redraw the outline.';
    }
  }
  const xs = p.map(q => q.x), ys = p.map(q => q.y);
  if (Math.max(...xs) - Math.min(...xs) > 10000 || Math.max(...ys) - Math.min(...ys) > 10000) return 'For this prototype, draw a field smaller than 10 km across.';
  if (polygonArea(p) < 1) return 'The boundary must enclose at least one square metre.';
  return '';
}
function inside(point, polygon) {
  let result = false;
  for (let i = 0, j = polygon.length - 1; i < polygon.length; j = i++) {
    const a = polygon[i], b = polygon[j];
    if ((a.y > point.y) !== (b.y > point.y) && point.x < (b.x - a.x) * (point.y - a.y) / (b.y - a.y) + a.x) result = !result;
  }
  return result;
}

export function isSegmentInsidePolygon(a, b, polygon) {
  if (!inside(a, polygon) || !inside(b, polygon)) return false;
  return !polygon.some((point, index) => intersects(a, b, point, polygon[(index + 1) % polygon.length]));
}
function edgeDistance(p, a, b) {
  const dx = b.x - a.x, dy = b.y - a.y;
  const t = Math.max(0, Math.min(1, ((p.x - a.x) * dx + (p.y - a.y) * dy) / (dx * dx + dy * dy)));
  return Math.hypot(p.x - a.x - t * dx, p.y - a.y - t * dy);
}
export function generateLayout(boundary, spacing, rowSpacing, buffer, pathWidth, angle) {
  const projection = projectBoundary(boundary), poly = projection.points;
  const theta = angle * rad, c = Math.cos(theta), s = Math.sin(theta);
  const rotate = p => ({ x: p.x * c + p.y * s, y: -p.x * s + p.y * c });
  const back = p => ({ x: p.x * c - p.y * s, y: p.x * s + p.y * c });
  const rotated = poly.map(rotate), xs = rotated.map(p => p.x), ys = rotated.map(p => p.y);
  const minX = Math.min(...xs), maxX = Math.max(...xs), minY = Math.min(...ys), maxY = Math.max(...ys);
  const cols = Math.floor((maxX - minX) / spacing) + 1, rows = Math.floor((maxY - minY) / rowSpacing) + 1;
  if (cols * rows > 100000) throw new Error('This spacing produces too many grid positions. Increase spacing or draw a smaller field.');
  const plants = [];
  for (let row = 0; row < rows; row++) for (let col = 0; col < cols; col++) {
    const x = minX + (col + 0.5) * spacing, y = minY + (row + 0.5) * rowSpacing;
    if (x > maxX || y > maxY || (pathWidth > 0 && Math.abs(x - (minX + maxX) / 2) < pathWidth / 2)) continue;
    const point = back({ x, y });
    if (!inside(point, poly)) continue;
    if (poly.some((p, i) => edgeDistance(point, p, poly[(i + 1) % poly.length]) < buffer)) continue;
    plants.push({ ...point, coordinates: unproject(point, projection), row });
  }
  return { projection, plants, area: polygonArea(poly), bounds: { minX: Math.min(...poly.map(p => p.x)), maxX: Math.max(...poly.map(p => p.x)), minY: Math.min(...poly.map(p => p.y)), maxY: Math.max(...poly.map(p => p.y)) } };
}
