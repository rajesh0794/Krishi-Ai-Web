const tab = await (await fetch('http://127.0.0.1:9223/json/new?about:blank', { method: 'PUT' })).json();
const ws = new WebSocket(tab.webSocketDebuggerUrl); await new Promise((resolve, reject) => { ws.onopen = resolve; ws.onerror = reject; });
let serial = 0; const pending = new Map(), errors = [];
ws.onmessage = event => {
  const m = JSON.parse(event.data);
  if (m.method === 'Runtime.exceptionThrown') errors.push(m.params.exceptionDetails.text);
  if (m.method === 'Fetch.requestPaused') {
    const source = 'import React from "/node_modules/.vite/deps/react.js"; export default function ProtectedRoute({children}) { return children; }';
    call('Fetch.fulfillRequest', { requestId: m.params.requestId, responseCode: 200, responseHeaders: [{name:'Content-Type',value:'text/javascript'}], body: Buffer.from(source).toString('base64') }).catch(() => {});
  }
  if (m.id && pending.has(m.id)) { const p = pending.get(m.id); pending.delete(m.id); m.error ? p.reject(m.error) : p.resolve(m.result); }
};
const call = (method, params = {}) => new Promise((resolve, reject) => { const id = ++serial; pending.set(id, { resolve, reject }); ws.send(JSON.stringify({ id, method, params })); });
await call('Page.enable'); await call('Runtime.enable'); await call('Network.enable'); await call('Network.setCacheDisabled', { cacheDisabled: true });
await call('Fetch.enable', { patterns: [{ urlPattern: '*ProtectedRoute.jsx*', requestStage: 'Request' }] });
const paths = ['/crop_recommendation','/soil/quality','/soil/detection','/soil/fertilizer','/disease/identify','/disease/flowers','/disease/vegetables','/disease/severity','/npk-calculator','/govt-schemes','/farmer-benefits'];
for (const width of [320, 768, 1280]) {
  await call('Emulation.setDeviceMetricsOverride', { width, height: 800, deviceScaleFactor: 1, mobile: width < 768 });
  for (const path of paths) {
    await call('Page.navigate', { url: `http://localhost:5173${path}` });
    for (let attempt = 0; attempt < 14; attempt++) {
      await new Promise(resolve => setTimeout(resolve, 500));
      const ready = await call('Runtime.evaluate', { returnByValue: true, expression: `document.body.innerText.trim().length > 10` });
      if (ready.result.value) break;
    }
    const result = await call('Runtime.evaluate', { returnByValue: true, expression: `JSON.stringify({path:location.pathname,width:innerWidth,scroll:document.documentElement.scrollWidth,body:document.body.innerText.slice(0,100)})` });
    const data = JSON.parse(result.result.value);
    if (data.path !== path || data.scroll > data.width + 2 || !data.body.trim()) console.log(JSON.stringify({ requested:path,...data }));
  }
  console.log('protected UI width checked:', width);
}
console.log('uncaught exceptions:',JSON.stringify(errors)); ws.close();
