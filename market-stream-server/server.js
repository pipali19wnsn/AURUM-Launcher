const http = require('http');
const WebSocket = require('ws');

const PORT = Number(process.env.PORT || 8080);
const API_KEY = process.env.TWELVE_DATA_API_KEY;
const SYMBOLS = process.env.TWELVE_DATA_SYMBOLS || 'AAPL,MSFT,NVDA,BTC/USD';
if (!API_KEY) {
  console.error('Missing TWELVE_DATA_API_KEY. Set it as a server environment secret.');
  process.exit(1);
}

const server = http.createServer((req, res) => {
  if (req.url === '/health') {
    res.writeHead(200, { 'content-type': 'application/json' });
    res.end(JSON.stringify({ ok: true, provider: 'Twelve Data', symbols: SYMBOLS.split(',') }));
    return;
  }
  res.writeHead(404); res.end('Not found');
});
const clients = new WebSocket.Server({ noServer: true });
server.on('upgrade', (req, socket, head) => {
  const url = new URL(req.url, `http://${req.headers.host}`);
  if (url.pathname !== '/stream') { socket.destroy(); return; }
  // Production: validate a short-lived user JWT here before accepting connections.
  clients.handleUpgrade(req, socket, head, ws => clients.emit('connection', ws, req));
});

clients.on('connection', ws => {
  ws.send(JSON.stringify({ event: 'status', connected: true, provider: 'Twelve Data' }));
});

let upstream;
let reconnectTimer;
let heartbeatTimer;
function connectProvider() {
  clearTimeout(reconnectTimer);
  upstream = new WebSocket(`wss://ws.twelvedata.com/v1/quotes/price?apikey=${encodeURIComponent(API_KEY)}`);
  upstream.on('open', () => {
    console.log('Twelve Data WebSocket connected. Subscribing:', SYMBOLS);
    upstream.send(JSON.stringify({ action: 'subscribe', params: { symbols: SYMBOLS } }));
    heartbeatTimer = setInterval(() => {
      if (upstream && upstream.readyState === WebSocket.OPEN) {
        upstream.send(JSON.stringify({ action: 'heartbeat' }));
      }
    }, 10000);
  });
  upstream.on('message', raw => {
    let item;
    try { item = JSON.parse(raw.toString()); } catch { return; }
    if (item.event !== 'price' || !item.symbol || !Number.isFinite(Number(item.price))) return;
    let timestampMs = Number(item.timestamp || 0);
    if (timestampMs > 0 && timestampMs < 1e12) timestampMs *= 1000;
    if (!timestampMs) timestampMs = Date.now();
    const payload = JSON.stringify({
      event: 'price', symbol: item.symbol, price: Number(item.price),
      timestampMs, dayVolume: item.day_volume == null ? null : Number(item.day_volume)
    });
    for (const client of clients.clients) {
      if (client.readyState === WebSocket.OPEN) client.send(payload);
    }
  });
  upstream.on('error', err => console.error('Provider WebSocket error:', err.message));
  upstream.on('close', () => {
    clearInterval(heartbeatTimer);
    console.warn('Provider disconnected; retrying in 5 seconds.');
    reconnectTimer = setTimeout(connectProvider, 5000);
  });
}
connectProvider();
server.listen(PORT, () => console.log(`AURUM market relay listening on :${PORT}`));
