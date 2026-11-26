'use strict';

const fs = require('node:fs');
const { randomBytes } = require('node:crypto');
const http = require('node:http');
const path = require('node:path');
const { URL } = require('node:url');
const { openDatabase } = require('./db');
const { readBearer, verifyToken } = require('./auth');
const { createService } = require('./service');
const { ApiError, normalizeText } = require('./util');

const DEFAULT_DB = path.join(__dirname, '..', 'data', 'jingyuan.db');
const ADMIN_ROOT = path.join(__dirname, '..', '..', 'admin');
const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.woff2': 'font/woff2',
};

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(body);
}

function sendOk(res, data, status = 200) {
  sendJson(res, status, { ok: true, data });
}

function sendError(res, error) {
  const status = error instanceof ApiError ? error.status : 500;
  const body = {
    ok: false,
    error: {
      code: error instanceof ApiError ? error.code : 'INTERNAL_ERROR',
      message: error instanceof ApiError ? error.message : '服务器处理请求时出现异常',
      ...(error instanceof ApiError ? error.extra : {}),
    },
  };
  if (!(error instanceof ApiError)) console.error('[api]', error);
  sendJson(res, status, body);
}

function readBody(req, limit = 1024 * 1024) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on('data', (chunk) => {
      size += chunk.length;
      if (size > limit) {
        reject(new ApiError(413, 'BODY_TOO_LARGE', '请求内容过大'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (!chunks.length) return resolve({});
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString('utf8')));
      } catch {
        reject(new ApiError(400, 'INVALID_JSON', '请求内容不是合法的 JSON'));
      }
    });
    req.on('error', reject);
  });
}

function setSecurityHeaders(res) {
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('X-Frame-Options', 'DENY');
  res.setHeader('Referrer-Policy', 'same-origin');
  res.setHeader('Permissions-Policy', 'geolocation=(), microphone=(), camera=()');
}

function serveStatic(req, res, pathname) {
  let relative = pathname.replace(/^\/admin(?=\/|$)/, '') || '/';
  if (relative === '/' || relative === '') relative = '/index.html';
  const filePath = path.resolve(ADMIN_ROOT, `.${relative}`);
  if (!filePath.startsWith(`${path.resolve(ADMIN_ROOT)}${path.sep}`)) {
    sendJson(res, 403, { ok: false, error: { code: 'FORBIDDEN', message: '禁止访问该路径' } });
    return;
  }
  fs.stat(filePath, (error, stat) => {
    if (error || !stat.isFile()) {
      if (!path.extname(relative)) {
        const fallback = path.join(ADMIN_ROOT, 'index.html');
        const stream = fs.createReadStream(fallback);
        res.writeHead(200, { 'Content-Type': MIME['.html'] });
        stream.pipe(res);
        return;
      }
      sendJson(res, 404, { ok: false, error: { code: 'NOT_FOUND', message: '页面不存在' } });
      return;
    }
    const ext = path.extname(filePath).toLowerCase();
    res.writeHead(200, {
      'Content-Type': MIME[ext] || 'application/octet-stream',
      'Content-Length': stat.size,
      'Cache-Control': ext === '.html' ? 'no-cache' : 'public, max-age=3600',
      'X-Content-Type-Options': 'nosniff',
    });
    fs.createReadStream(filePath).pipe(res);
  });
}

function createApplication(options = {}) {
  const dbPath = options.dbPath || process.env.DB_PATH || DEFAULT_DB;
  const secret = options.secret || process.env.SESSION_SECRET || randomBytes(48).toString('hex');
  const db = options.db || openDatabase({ dbPath, reset: Boolean(options.reset), now: options.now, adminPassword: options.adminPassword });
  const service = createService({
    db,
    secret,
    now: options.now,
    config: {
      demoMode: options.demoMode,
      graceMinutes: options.graceMinutes ?? process.env.GRACE_MINUTES,
      cancelBeforeMinutes: options.cancelBeforeMinutes ?? process.env.CANCEL_BEFORE_MINUTES,
      blacklistHours: options.blacklistHours ?? process.env.BLACKLIST_HOURS,
      noShowLimit: options.noShowLimit ?? process.env.NO_SHOW_LIMIT,
      noShowWindowDays: options.noShowWindowDays ?? process.env.NO_SHOW_WINDOW_DAYS,
      maxAdvanceDays: options.maxAdvanceDays ?? process.env.MAX_ADVANCE_DAYS,
      maxReserveHours: options.maxReserveHours ?? process.env.MAX_RESERVE_HOURS,
      wechatAppId: options.wechatAppId,
      wechatSecret: options.wechatSecret,
    },
  });

  function authenticate(req, role = 'student') {
    const payload = verifyToken(readBearer(req.headers), secret);
    if (!payload) throw new ApiError(401, 'UNAUTHORIZED', '登录状态已失效，请重新登录');
    const user = service.queryUserById(payload.uid);
    if (!user) throw new ApiError(401, 'UNAUTHORIZED', '账号不存在，请重新登录');
    if (role === 'admin' && user.role !== 'admin') {
      throw new ApiError(403, 'ADMIN_REQUIRED', '需要管理员权限');
    }
    if (role === 'student' && user.role !== 'student') {
      throw new ApiError(403, 'STUDENT_REQUIRED', '请使用学生账号登录');
    }
    return user;
  }

  async function handleApi(req, res, url) {
    const pathname = url.pathname.replace(/\/+$/, '') || '/';
    const method = req.method;
    const query = Object.fromEntries(url.searchParams.entries());

    if (method === 'GET' && pathname === '/api/health') {
      return sendOk(res, { status: 'ok', time: new Date().toISOString() });
    }
    if (method === 'GET' && pathname === '/api/meta') {
      return sendOk(res, {
        buildings: service.getBuildings(),
        graceMinutes: service.settings.graceMinutes,
        cancelBeforeMinutes: service.settings.cancelBeforeMinutes,
        maxAdvanceDays: service.settings.maxAdvanceDays,
        blacklistHours: service.settings.blacklistHours,
        noShowLimit: service.settings.noShowLimit,
        noShowWindowDays: service.settings.noShowWindowDays,
        feedbackCategories: ['设施报修', '环境问题', '服务建议', '其他'],
      });
    }
    if (method === 'POST' && pathname === '/api/auth/wx-login') {
      const body = await readBody(req);
      return sendOk(res, await service.wxLogin(body));
    }
    if (method === 'POST' && pathname === '/api/auth/bind') {
      const body = await readBody(req);
      return sendOk(res, service.bindStudent(body));
    }
    if (method === 'POST' && pathname === '/api/auth/admin-login') {
      const body = await readBody(req);
      return sendOk(res, service.adminLogin(body), 200);
    }
    if (method === 'POST' && pathname === '/api/auth/demo-login') {
      const body = await readBody(req);
      return sendOk(res, service.demoLogin(body));
    }

    if (method === 'GET' && pathname === '/api/me') {
      const user = authenticate(req);
      return sendOk(res, service.publicUser(user));
    }
    if (method === 'PATCH' && pathname === '/api/me') {
      const user = authenticate(req);
      const body = await readBody(req);
      return sendOk(res, service.updateProfile(user.id, body));
    }
    if (method === 'GET' && pathname === '/api/home') {
      const user = authenticate(req);
      return sendOk(res, service.getHome(user.id));
    }
    if (method === 'GET' && pathname === '/api/stats') {
      const user = authenticate(req);
      return sendOk(res, service.getStats(user.id));
    }
    if (method === 'GET' && pathname === '/api/rooms/buildings') {
      return sendOk(res, service.getBuildings());
    }
    if (method === 'GET' && pathname === '/api/rooms') {
      const user = authenticate(req);
      return sendOk(res, service.listRooms(user.id, {
        building: query.building || '',
        openNow: query.openNow === '1' || query.openNow === 'true',
      }));
    }
    let match = pathname.match(/^\/api\/rooms\/(\d+)\/seats$/);
    if (method === 'GET' && match) {
      const user = authenticate(req);
      return sendOk(res, service.listSeats(user.id, Number(match[1]), {
        date: query.date,
        start: query.start,
        end: query.end,
      }));
    }
    match = pathname.match(/^\/api\/rooms\/(\d+)\/favorite$/);
    if (match && ['POST', 'DELETE'].includes(method)) {
      const user = authenticate(req);
      return sendOk(res, service.toggleFavorite(user.id, Number(match[1])));
    }
    match = pathname.match(/^\/api\/rooms\/(\d+)$/);
    if (method === 'GET' && match) {
      const user = authenticate(req);
      return sendOk(res, service.getRoom(user.id, Number(match[1])));
    }
    if (method === 'GET' && pathname === '/api/reservations') {
      const user = authenticate(req);
      return sendOk(res, service.listMyReservations(user.id, { type: query.type || 'active' }));
    }
    if (method === 'POST' && pathname === '/api/reservations') {
      const user = authenticate(req);
      const body = await readBody(req);
      return sendOk(res, service.createReservation(user, body), 201);
    }
    match = pathname.match(/^\/api\/reservations\/(\d+)\/(cancel|check-in|leave|return|check-out)$/);
    if (method === 'POST' && match) {
      const user = authenticate(req);
      const id = Number(match[1]);
      const action = match[2];
      if (action === 'cancel') return sendOk(res, service.cancelReservation(user, id));
      if (action === 'check-in') return sendOk(res, service.checkIn(user, id));
      if (action === 'leave') {
        const body = await readBody(req);
        return sendOk(res, service.startLeave(user, id, body.minutes));
      }
      if (action === 'return') return sendOk(res, service.returnSeat(user, id));
      if (action === 'check-out') return sendOk(res, service.checkOut(user, id));
    }
    match = pathname.match(/^\/api\/reservations\/(\d+)$/);
    if (method === 'GET' && match) {
      const user = authenticate(req);
      const rows = service.listMyReservations(user.id, { type: 'all' });
      const item = rows.find((row) => row.id === Number(match[1]));
      if (!item) throw new ApiError(404, 'RESERVATION_NOT_FOUND', '预约单不存在');
      return sendOk(res, item);
    }
    if (method === 'GET' && pathname === '/api/feedback') {
      const user = authenticate(req);
      return sendOk(res, service.listFeedback(user.id));
    }
    if (method === 'POST' && pathname === '/api/feedback') {
      const user = authenticate(req);
      const body = await readBody(req);
      return sendOk(res, service.createFeedback(user.id, body), 201);
    }

    if (method === 'GET' && pathname === '/api/admin/overview') {
      authenticate(req, 'admin');
      return sendOk(res, service.adminOverview());
    }
    if (method === 'GET' && pathname === '/api/admin/rooms') {
      authenticate(req, 'admin');
      return sendOk(res, service.adminListRooms());
    }
    if (method === 'POST' && pathname === '/api/admin/rooms') {
      authenticate(req, 'admin');
      const body = await readBody(req);
      return sendOk(res, service.adminSaveRoom(body), 201);
    }
    match = pathname.match(/^\/api\/admin\/rooms\/(\d+)\/seats\/batch$/);
    if (method === 'POST' && match) {
      authenticate(req, 'admin');
      const body = await readBody(req);
      return sendOk(res, service.adminBatchSeats(Number(match[1]), body), 201);
    }
    match = pathname.match(/^\/api\/admin\/rooms\/(\d+)\/seats$/);
    if (method === 'GET' && match) {
      authenticate(req, 'admin');
      return sendOk(res, service.adminSeats(Number(match[1])));
    }
    match = pathname.match(/^\/api\/admin\/rooms\/(\d+)$/);
    if (match && method === 'PUT') {
      authenticate(req, 'admin');
      const body = await readBody(req);
      return sendOk(res, service.adminSaveRoom(body, Number(match[1])));
    }
    if (match && method === 'DELETE') {
      authenticate(req, 'admin');
      return sendOk(res, service.adminDeleteRoom(Number(match[1])));
    }
    match = pathname.match(/^\/api\/admin\/seats\/(\d+)$/);
    if (match && method === 'PATCH') {
      authenticate(req, 'admin');
      const body = await readBody(req);
      return sendOk(res, service.adminUpdateSeat(Number(match[1]), body));
    }
    if (match && method === 'DELETE') {
      authenticate(req, 'admin');
      return sendOk(res, service.adminDeleteSeat(Number(match[1])));
    }
    if (method === 'GET' && pathname === '/api/admin/reservations') {
      authenticate(req, 'admin');
      return sendOk(res, service.adminReservations(query));
    }
    if (method === 'GET' && pathname === '/api/admin/violations') {
      authenticate(req, 'admin');
      return sendOk(res, service.adminViolations(query));
    }
    if (method === 'GET' && pathname === '/api/admin/blacklist') {
      authenticate(req, 'admin');
      return sendOk(res, service.adminBlacklist(query));
    }
    match = pathname.match(/^\/api\/admin\/blacklist\/(\d+)\/release$/);
    if (method === 'POST' && match) {
      const admin = authenticate(req, 'admin');
      return sendOk(res, service.releaseBlacklist(admin.id, Number(match[1])));
    }
    if (method === 'GET' && pathname === '/api/admin/feedback') {
      authenticate(req, 'admin');
      return sendOk(res, service.adminFeedback(query));
    }
    match = pathname.match(/^\/api\/admin\/feedback\/(\d+)$/);
    if (method === 'PATCH' && match) {
      authenticate(req, 'admin');
      const body = await readBody(req);
      return sendOk(res, service.updateFeedback(0, Number(match[1]), body));
    }
    if (method === 'POST' && pathname === '/api/admin/tasks/run') {
      authenticate(req, 'admin');
      return sendOk(res, service.runTasks());
    }
    throw new ApiError(404, 'API_NOT_FOUND', '接口不存在');
  }

  const server = http.createServer(async (req, res) => {
    setSecurityHeaders(res);
    res.setHeader('Access-Control-Allow-Origin', '*');
    res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, PATCH, DELETE, OPTIONS');
    if (req.method === 'OPTIONS') {
      res.writeHead(204);
      res.end();
      return;
    }
    let url;
    try {
      url = new URL(req.url, `http://${req.headers.host || '127.0.0.1'}`);
    } catch {
      sendJson(res, 400, { ok: false, error: { code: 'INVALID_URL', message: '请求地址无效' } });
      return;
    }
    if (!url.pathname.startsWith('/api/')) {
      if (url.pathname === '/' || url.pathname === '/admin') {
        res.writeHead(302, { Location: '/admin/' });
        res.end();
        return;
      }
      serveStatic(req, res, url.pathname);
      return;
    }
    try {
      await handleApi(req, res, url);
    } catch (error) {
      sendError(res, error);
    }
  });

  let timer = null;
  function startScheduler() {
    if (timer) return;
    const tick = () => {
      try {
        service.runTasks();
      } catch (error) {
        console.error('[scheduler]', error);
      }
    };
    tick();
    timer = setInterval(tick, 30 * 1000);
    timer.unref();
  }

  function start(port = Number(process.env.PORT) || 3000, host = '127.0.0.1') {
    return new Promise((resolve) => {
      server.listen(port, host, () => {
        startScheduler();
        const address = server.address();
        resolve({ port: address.port, host, url: `http://${host}:${address.port}` });
      });
    });
  }

  function close() {
    if (timer) clearInterval(timer);
    timer = null;
    return new Promise((resolve) => {
      if (!server.listening) {
        db.close();
        resolve();
        return;
      }
      server.close(() => {
        try { db.close(); } catch { /* 忽略重复关闭 */ }
        resolve();
      });
    });
  }

  return { server, db, service, start, close, dbPath, adminRoot: ADMIN_ROOT };
}

if (require.main === module) {
  const app = createApplication();
  app.start().then(({ url }) => {
    console.log('');
    console.log('  静园自习室座位预约系统已启动');
    console.log(`  管理后台：${url}/admin/`);
    console.log(`  接口地址：${url}/api`);
    console.log('  管理员账号：admin，首次启动时用 DEMO_ADMIN_PASSWORD 设置密码');
    console.log('  按 Ctrl+C 停止服务');
    console.log('');
  }).catch((error) => {
    console.error('启动失败：', error);
    process.exitCode = 1;
  });
  const shutdown = async () => {
    await app.close();
    process.exit(0);
  };
  process.on('SIGINT', shutdown);
  process.on('SIGTERM', shutdown);
}

module.exports = { createApplication };
