import { writeFile } from 'node:fs/promises';
const tab = await (await fetch('http://127.0.0.1:9223/json/new?about:blank', { method: 'PUT' })).json();
const ws = new WebSocket(tab.webSocketDebuggerUrl); await new Promise((resolve, reject) => { ws.onopen = resolve; ws.onerror = reject; });
let serial = 0; const pending = new Map(), errors = [];
ws.onmessage = event => { const m = JSON.parse(event.data); if (m.method === 'Runtime.exceptionThrown') errors.push(m.params.exceptionDetails.text); if (m.id && pending.has(m.id)) { const p = pending.get(m.id); pending.delete(m.id); m.error ? p.reject(m.error) : p.resolve(m.result); } };
const call = (method, params = {}) => new Promise((resolve, reject) => { const id = ++serial; pending.set(id, { resolve, reject }); ws.send(JSON.stringify({ id, method, params })); });
await call('Page.enable'); await call('Runtime.enable'); await call('Emulation.setDeviceMetricsOverride', { width: 375, height: 812, deviceScaleFactor: 1, mobile: true });
for (const [name, path] of [['home','/'],['explore','/explore'],['farm','/farm-twin'],['login','/login']]) {
  await call('Page.navigate', { url: `http://localhost:5173${path}` }); await new Promise(resolve => setTimeout(resolve, 2500));
  const result = await call('Runtime.evaluate', { returnByValue: true, expression: `JSON.stringify({path:location.pathname,chatOpen:!!document.querySelector('#farm-assistant'),width:innerWidth,scrollWidth:document.documentElement.scrollWidth,body:document.body.innerText.slice(0,120)})` });
  console.log(name, result.result.value);
  const shot = await call('Page.captureScreenshot', { format: 'png' }); await writeFile(`ui-${name}-tmp.png`, Buffer.from(shot.data, 'base64'));
  if (name === 'home') {
    const click = await call('Runtime.evaluate', { returnByValue: true, expression: `(()=>{let btn=document.querySelector('[aria-label="Toggle menu"]');if(!btn)return 'missing';btn.click();return btn.getAttribute('aria-expanded')})()` });
    console.log('mobile menu expanded:', click.result.value);
  }
}
console.log('uncaught exceptions:', JSON.stringify(errors)); ws.close();
