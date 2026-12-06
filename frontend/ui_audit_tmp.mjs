import { writeFile } from 'node:fs/promises';

const tab = await (await fetch('http://127.0.0.1:9223/json/new?about:blank', { method: 'PUT' })).json();
const ws = new WebSocket(tab.webSocketDebuggerUrl);
await new Promise((resolve, reject) => { ws.onopen = resolve; ws.onerror = reject; });
let serial = 0;
const pending = new Map();
ws.onmessage = event => { const message = JSON.parse(event.data); if (message.id && pending.has(message.id)) { const { resolve, reject } = pending.get(message.id); pending.delete(message.id); message.error ? reject(message.error) : resolve(message.result); } };
const call = (method, params = {}) => new Promise((resolve, reject) => { const id = ++serial; pending.set(id, { resolve, reject }); ws.send(JSON.stringify({ id, method, params })); });
await call('Page.enable'); await call('Runtime.enable');
const paths = ['/', '/explore', '/farm-twin', '/irrigation-planner', '/crop_prices', '/login', '/signup', '/news', '/about', '/whyai', '/MushroomEdibility', '/soil/quality', '/disease/flowers', '/profile'];
for (const width of [320, 375, 768, 1024, 1440]) {
  await call('Emulation.setDeviceMetricsOverride', { width, height: 800, deviceScaleFactor: 1, mobile: width < 768 });
  for (const path of paths) {
    await call('Page.navigate', { url: `http://localhost:5173${path}` });
    await new Promise(resolve => setTimeout(resolve, 1800));
    const response = await call('Runtime.evaluate', { returnByValue: true, expression: `JSON.stringify({path:location.pathname,width:innerWidth,scroll:document.documentElement.scrollWidth,title:document.title,body:document.body.innerText.slice(0,200),overflow:[...document.querySelectorAll('body *')].filter(e=>{const r=e.getBoundingClientRect(),s=getComputedStyle(e);return r.width>0&&s.position!=='fixed'&&r.right>innerWidth+3&&s.visibility!=='hidden'&&s.display!=='none'}).slice(0,4).map(e=>({tag:e.tagName,cls:String(e.className).slice(0,80),right:Math.round(e.getBoundingClientRect().right)}))})` });
    const data = JSON.parse(response.result.value);
    if (data.scroll > data.width + 2 || !data.body.trim() || data.body.includes('Unexpected Application Error')) console.log(JSON.stringify({ request: path, ...data }));
    if (width === 375 && path === '/') { const shot = await call('Page.captureScreenshot', { format: 'png' }); await writeFile('ui-audit-home-tmp.png', Buffer.from(shot.data, 'base64')); }
  }
  console.log('checked width', width);
}
ws.close();
