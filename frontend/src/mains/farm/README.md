# Digital farm planning prototype

Open `/farm-twin`, find the field, click the boundary corners in order, and generate a layout. The map defaults to Esri World Imagery and can be switched to OpenStreetMap street tiles. Search by place or by `latitude, longitude`; submitted place searches are sent to the Photon public geocoding service, which has no availability guarantee. `VITE_FARM_GEOCODER_URL` can point to a compatible Photon service and `VITE_FARM_SATELLITE_TILE_URL` can configure a suitable licensed satellite tile service. Ensure attribution and licensing match the chosen provider. The browser's location button is optional. GeoJSON exports the outline and all generated plant points in longitude/latitude order; PDF exports a summary. Plans are not saved automatically and are lost on reload unless exported.

Boundary points are numbered and can be dragged. Finish marking to prevent additional points while moving around the map; choose Add more corners to resume. Fit field returns the view to the marked boundary. Imagery above native zoom level 17 is enlarged rather than requesting potentially unavailable tiles; this does not add image detail.

Area and positions use a local planar approximation, restricted to fields under 10 km across. The layout uses a regular grid, a setback, and an optional central strip in the grid's coordinate system. The strip excludes planting points; it is not a surveyed or mapped pathway. Spacing defaults are illustrative. The preview shows at most 1,000 plants while the exports include all generated points.

The acreage calculator can show a separate 3D illustration using either the estimated capacity or an entered plant target. Its square field and positions are illustrative, without geographic coordinates or exact spacing. A mapped layout uses the actual drawn boundary; its count and exports are separate from the acreage target.

Elevation is optional and requested only when the user clicks the button. It sends 25 coordinates from the field's bounding rectangle to Open Topo Data's public SRTM 90 m endpoint. The wireframe represents those coarse samples with 2× vertical exaggeration, separately from the flat plantation diagram. Missing or failed elevation results are reported rather than fabricated. Maps and elevation require internet access.

This prototype does not provide LiDAR, crop suitability, terrain-aware optimization, irrigation design, drainage, slope or water-flow analysis, connected sensors, persistence, or a surveyed farm model. These require suitable data, validation, and additional implementation.
