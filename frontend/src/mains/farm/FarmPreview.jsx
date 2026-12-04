import { useEffect, useMemo } from 'react';
import { Canvas, useThree } from '@react-three/fiber';
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js';
import { Shape, ShapeGeometry, BufferGeometry, Float32BufferAttribute, DoubleSide } from 'three';

function Controls() {
  const { camera, gl } = useThree();
  useEffect(() => {
    const controls = new OrbitControls(camera, gl.domElement);
    controls.enableDamping = true;
    const render = () => controls.update();
    let id;
    const tick = () => { render(); id = requestAnimationFrame(tick); };
    tick();
    return () => { cancelAnimationFrame(id); controls.dispose(); };
  }, [camera, gl]);
  return null;
}
function Scene({ layout, terrain, irrigation }) {
  const { points } = layout.projection, { bounds } = layout;
  const width = Math.max(bounds.maxX - bounds.minX, 1), depth = Math.max(bounds.maxY - bounds.minY, 1);
  const size = Math.max(width, depth), scale = 8 / size;
  const centerX = (bounds.minX + bounds.maxX) / 2, centerY = (bounds.minY + bounds.maxY) / 2;
  const scaled = p => [(p.x - centerX) * scale, -(p.y - centerY) * scale];
  const shape = useMemo(() => {
    const next = new Shape();
    points.forEach((p, i) => { const [x, z] = scaled(p); if (!i) next.moveTo(x, -z); else next.lineTo(x, -z); });
    next.closePath();
    return new ShapeGeometry(next);
  }, [layout]);
  const terrainGeometry = useMemo(() => {
    if (!terrain) return null;
    const vertices = [], indices = [], minHeight = Math.min(...terrain);
    for (let row = 0; row < 5; row++) for (let col = 0; col < 5; col++) {
      const x = bounds.minX + width * col / 4, y = bounds.minY + depth * row / 4;
      const [sx, sz] = scaled({ x, y });
      vertices.push(sx, (terrain[row * 5 + col] - minHeight) * scale * 2, sz);
    }
    for (let row = 0; row < 4; row++) for (let col = 0; col < 4; col++) {
      const a = row * 5 + col, b = a + 1, c = a + 5, d = c + 1;
      indices.push(a, c, b, b, c, d);
    }
    const geometry = new BufferGeometry();
    geometry.setAttribute('position', new Float32BufferAttribute(vertices, 3));
    geometry.setIndex(indices); geometry.computeVertexNormals(); return geometry;
  }, [layout, terrain]);
  const irrigationLines = useMemo(() => {
    if (!irrigation?.lines?.length) return null;
    const vertices = [];
    irrigation.lines.forEach(([a, b]) => {
      const [ax, az] = scaled(a), [bx, bz] = scaled(b);
      if (irrigation.method === 'subsurface') {
        for (let step = 0; step < 8; step += 2) {
          const start = step / 8, end = (step + 1) / 8;
          vertices.push(ax + (bx - ax) * start, 0.08, az + (bz - az) * start, ax + (bx - ax) * end, 0.08, az + (bz - az) * end);
        }
      } else vertices.push(ax, 0.08, az, bx, 0.08, bz);
    });
    const geometry = new BufferGeometry();
    geometry.setAttribute('position', new Float32BufferAttribute(vertices, 3));
    return geometry;
  }, [layout, irrigation]);
  useEffect(() => () => shape.dispose(), [shape]);
  useEffect(() => () => terrainGeometry?.dispose(), [terrainGeometry]);
  useEffect(() => () => irrigationLines?.dispose(), [irrigationLines]);
  // Terrain is coarse and spans the bounding rectangle; the flat field and trees
  // are a separate planning diagram so their height is not mistaken for measured ground.
  return <>
    <ambientLight intensity={1.6} /><directionalLight position={[6, 12, 8]} intensity={2} />
    <mesh geometry={shape} rotation={[-Math.PI / 2, 0, 0]} position={[0, 0.02, 0]}><meshStandardMaterial color="#477b45" side={DoubleSide} /></mesh>
    {irrigationLines && <lineSegments geometry={irrigationLines}><lineBasicMaterial color={irrigation.method === 'furrow' ? '#fbbf24' : irrigation.method === 'subsurface' ? '#d8b4fe' : '#48b7e8'} /></lineSegments>}
    {layout.plants.slice(0, 1000).map((p, i) => { const [x, z] = scaled(p); const pointColor = { drip: '#68cffa', subsurface: '#e9d5ff', furrow: '#fde68a', sprinkler: '#68cffa', basin: '#bef264' }[irrigation?.method] || '#a3e56c'; return <mesh key={i} position={[x, 0.12, z]}><sphereGeometry args={[0.06, 6, 5]} /><meshStandardMaterial color={pointColor} /></mesh>; })}
    {irrigation && ['sprinkler', 'basin'].includes(irrigation.method) && layout.plants.slice(0, 200).map((p, i) => { const [x, z] = scaled(p), radius = irrigation.radius * scale; return <mesh key={`ring-${i}`} position={[x, 0.06, z]} rotation={[-Math.PI / 2, 0, 0]}><ringGeometry args={[Math.max(0, radius - (irrigation.method === 'basin' ? 0.05 : 0.025)), radius, 32]} /><meshBasicMaterial color={irrigation.method === 'basin' ? '#fbbf24' : '#70cdf1'} side={DoubleSide} transparent opacity={0.85} /></mesh>; })}
    {terrainGeometry && <mesh geometry={terrainGeometry} position={[0, -1.8, 0]}><meshStandardMaterial color="#a78962" side={DoubleSide} wireframe /></mesh>}
    <gridHelper args={[10, 10, '#c4d6c1', '#e5ece2']} position={[0, -0.02, 0]} />
    <Controls />
  </>;
}
export default function FarmPreview({ layout, terrain, irrigation }) {
  const supported = useMemo(() => { try { const canvas = document.createElement('canvas'); return !!(canvas.getContext('webgl2') || canvas.getContext('webgl')); } catch { return false; } }, []);
  if (!supported) return <div className="grid h-80 place-items-center rounded-2xl bg-slate-100 p-6 text-center text-sm text-slate-600">3D preview is unavailable in this browser. Your map and exports still work.</div>;
  const legends = { drip: 'Blue lines: drip rows', subsurface: 'Dashed purple lines: subsurface rows', furrow: 'Gold lines: furrow rows', sprinkler: 'Blue circles: entered sprinkler radius', basin: 'Gold circles: entered basin radius' };
  return <div className="relative h-80 overflow-hidden rounded-2xl bg-[#edf4ec]">{irrigation && <span className="pointer-events-none absolute left-4 top-4 z-10 rounded-lg bg-white/90 px-3 py-2 text-xs font-semibold text-slate-700" aria-live="polite">{legends[irrigation.method]}</span>}<Canvas camera={{ position: [8, 9, 10], fov: 42, near: 0.1, far: 1000 }}><Scene layout={layout} terrain={terrain} irrigation={irrigation} /></Canvas></div>;
}
