# Irrigation planner prototype

Open `/irrigation-planner` from the Farm menu, draw a boundary or import a Farm Twin GeoJSON file, optionally mark a water source, and generate a sketch. A mapped Farm Twin plan can also be sent directly to the irrigation planner using **Explore irrigation**. Only its boundary, crop and spacing are transferred; existing planting positions, terrain and access strips are not copied. The planner's sketch is regenerated independently.

Drip, subsurface drip and furrow sketches use straight line segments between adjacent points in each row. Segments that intersect or leave a concave field are omitted. Segment length excludes a mainline and connections. Sprinkler and basin circles use the radius entered by the user and can extend outside the field; they do not calculate actual water coverage. The displayed 3D field is flat, and the separate optional SRTM wireframe does not influence the layout.

Estimated water is simply the number of illustrative points multiplied by a user-entered litres-per-point value. Row-segment cost uses a user-entered price per metre and excludes mainlines, valves, pumps and labor. PDF and GeoJSON are conceptual sketches; no plans are saved automatically. Mapping and optional elevation require internet access.

This is not an engineered hydraulic design or agronomic recommendation. It does not determine crop water needs, slope, surface water flow, waterlogging, pressure, flow rate, scheduling, pump capacity or terrain-aware optimization. Centre pivot and contour layouts are not implemented. A qualified irrigation specialist must validate any eventual installation.

The 3D preview is loaded on demand. If Vite reports `Outdated Optimize Dep` or a dynamic import fails after dependencies change, export the current plan, restart the frontend development server, and reload the browser tab. The Vite configuration pre-bundles the 3D dependencies at startup to reduce this problem. Multiple dev servers should not share and rebuild the same dependency cache simultaneously.
