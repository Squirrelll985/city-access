import http from 'node:http';
import { readFile } from 'node:fs/promises';
import { extname, join, normalize, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = resolve(fileURLToPath(new URL('..', import.meta.url)));
const PORT = Number(process.env.PORT || 8765);
const HOST = '127.0.0.1';
const TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.md': 'text/markdown; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.gif': 'image/gif',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2'
};

const send = (res, status, body, headers = {}) => {
  res.writeHead(status, {
    'Cache-Control': 'no-store, max-age=0',
    'X-Content-Type-Options': 'nosniff',
    ...headers
  });
  res.end(body);
};

const server = http.createServer(async (req, res) => {
  try {
    if (req.url === '/__health') return send(res, 200, 'ok', { 'Content-Type': 'text/plain; charset=utf-8' });
    if (req.url === '/favicon.ico') return send(res, 204, '');

    const url = new URL(req.url || '/', `http://${HOST}:${PORT}`);
    let pathname = decodeURIComponent(url.pathname);
    if (pathname === '/' || pathname === '') pathname = '/index.html';

    const file = normalize(join(ROOT, pathname));
    if (file !== ROOT && !file.startsWith(ROOT + sep)) return send(res, 403, 'forbidden');

    const body = await readFile(file);
    const type = TYPES[extname(file).toLowerCase()] || 'application/octet-stream';
    send(res, 200, req.method === 'HEAD' ? '' : body, { 'Content-Type': type, 'Content-Length': body.length });
  } catch (error) {
    if (error && error.code === 'ENOENT') return send(res, 404, 'not found');
    send(res, 500, 'server error');
  }
});

server.listen(PORT, HOST, () => {
  console.log(`THE NULL preview: http://${HOST}:${PORT}/`);
  console.log(`Window Census direct: http://${HOST}:${PORT}/city.html#census`);
});
