'use strict';

const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const test = require('node:test');
const assert = require('node:assert/strict');
const { createApplication } = require('../src/app');
const adminPassword = require('node:crypto').randomBytes(16).toString('hex');

function tempDb(name) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), `jingyuan-${name}-`));
  return { dir, dbPath: path.join(dir, 'test.db') };
}

async function startApp(options) {
  const app = createApplication({ ...options, adminPassword });
  await new Promise((resolve) => app.server.listen(0, '127.0.0.1', resolve));
  const { port } = app.server.address();
  return { app, base: `http://127.0.0.1:${port}` };
}

async function request(base, route, { method = 'GET', body, token } = {}) {
  const response = await fetch(`${base}${route}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const json = await response.json();
  return { status: response.status, json };
}

test('学生预约、签到、暂离与后台管理主流程', async (t) => {
  const temp = tempDb('flow');
  let clock = new Date(2026, 10, 18, 8, 55, 0);
  const { app, base } = await startApp({
    dbPath: temp.dbPath,
    reset: true,
    now: () => clock,
    secret: 'test-secret',
  });
  t.after(async () => {
    await app.close();
    fs.rmSync(temp.dir, { recursive: true, force: true });
  });

  const setNow = (value) => { clock = new Date(value); };

  await t.test('健康检查与管理员登录', async () => {
    const health = await request(base, '/api/health');
    assert.equal(health.status, 200);
    assert.equal(health.json.data.status, 'ok');

    const bad = await request(base, '/api/auth/admin-login', {
      method: 'POST',
      body: { username: 'admin', password: 'wrong' },
    });
    assert.equal(bad.status, 401);

    const good = await request(base, '/api/auth/admin-login', {
      method: 'POST',
      body: { username: 'admin', password: adminPassword },
    });
    assert.equal(good.status, 200);
    assert.ok(good.json.data.token);
    assert.equal(good.json.data.user.role, 'admin');
  });

  const admin = await request(base, '/api/auth/admin-login', {
    method: 'POST',
    body: { username: 'admin', password: adminPassword },
  });
  const adminToken = admin.json.data.token;

  await t.test('微信模拟登录、学号绑定与个人信息', async () => {
    const login = await request(base, '/api/auth/wx-login', {
      method: 'POST',
      body: { code: 'mock-code-001', devKey: 'device-student-one' },
    });
    assert.equal(login.status, 200);
    assert.equal(login.json.data.needBind, true);

    const bound = await request(base, '/api/auth/bind', {
      method: 'POST',
      body: {
        ticket: login.json.data.bindTicket,
        studentNo: '2023010101',
        name: '林晓',
      },
    });
    assert.equal(bound.status, 200);
    assert.equal(bound.json.data.user.studentNo, '2023010101');
    assert.ok(bound.json.data.token);
    global.studentToken = bound.json.data.token;

    const me = await request(base, '/api/me', { token: global.studentToken });
    assert.equal(me.status, 200);
    assert.equal(me.json.data.name, '林晓');

    const updated = await request(base, '/api/me', {
      method: 'PATCH',
      token: global.studentToken,
      body: { phone: '13912345678' },
    });
    assert.equal(updated.json.data.phone, '13912345678');
  });

  const studentToken = global.studentToken;

  await t.test('自习室列表、筛选与座位状态', async () => {
    const buildings = await request(base, '/api/rooms/buildings');
    assert.equal(buildings.status, 200);
    assert.ok(buildings.json.data.length >= 3);

    const rooms = await request(base, `/api/rooms?building=${encodeURIComponent('图书馆')}`, { token: studentToken });
    assert.ok(rooms.json.data.every((room) => room.building === '图书馆'));
    assert.ok(rooms.json.data[0].totalSeats > 0);

    const seats = await request(base, '/api/rooms/1/seats?date=2026-11-20&start=10:00&end=12:00', {
      token: studentToken,
    });
    assert.equal(seats.status, 200);
    assert.equal(seats.json.data.seats.length, 32);
    assert.ok(seats.json.data.seats.some((seat) => seat.status === 'available'));
  });

  let reservationId;
  await t.test('创建预约并生成预约单', async () => {
    const seats = await request(base, '/api/rooms/1/seats?date=2026-11-20&start=10:00&end=12:00', {
      token: studentToken,
    });
    const seat = seats.json.data.seats.find((item) => item.status === 'available');
    const created = await request(base, '/api/reservations', {
      method: 'POST',
      token: studentToken,
      body: {
        seatId: seat.id,
        date: '2026-11-20',
        startTime: '10:00',
        endTime: '12:00',
      },
    });
    assert.equal(created.status, 201);
    assert.equal(created.json.data.status, 'reserved');
    assert.match(created.json.data.orderNo, /^JY\d{17}$/);
    reservationId = created.json.data.id;
  });

  await t.test('同一座位时段冲突校验', async () => {
    const login = await request(base, '/api/auth/wx-login', {
      method: 'POST',
      body: { code: 'mock-code-002', devKey: 'device-student-two' },
    });
    const bound = await request(base, '/api/auth/bind', {
      method: 'POST',
      body: {
        ticket: login.json.data.bindTicket,
        studentNo: '2023999999',
        name: '测试同学',
      },
    });
    const secondToken = bound.json.data.token;
    const seats = await request(base, '/api/rooms/1/seats?date=2026-11-20&start=10:00&end=12:00', {
      token: secondToken,
    });
    const occupied = seats.json.data.seats.find((item) => item.status === 'reserved');
    assert.ok(occupied);
    const conflict = await request(base, '/api/reservations', {
      method: 'POST',
      token: secondToken,
      body: {
        seatId: occupied.id,
        date: '2026-11-20',
        startTime: '10:00',
        endTime: '12:00',
      },
    });
    assert.equal(conflict.status, 409);
    assert.equal(conflict.json.error.code, 'SEAT_CONFLICT');
  });

  await t.test('开场前 30 分钟取消规则', async () => {
    const seats = await request(base, '/api/rooms/2/seats?date=2026-11-21&start=14:00&end=16:00', {
      token: studentToken,
    });
    const seat = seats.json.data.seats.find((item) => item.status === 'available');
    const created = await request(base, '/api/reservations', {
      method: 'POST',
      token: studentToken,
      body: { seatId: seat.id, date: '2026-11-21', startTime: '14:00', endTime: '16:00' },
    });
    assert.equal(created.status, 201);

    setNow(new Date(2026, 10, 21, 13, 35, 0));
    const late = await request(base, `/api/reservations/${created.json.data.id}/cancel`, {
      method: 'POST',
      token: studentToken,
    });
    assert.equal(late.status, 409);
    assert.equal(late.json.error.code, 'CANCEL_TOO_LATE');

    setNow(new Date(2026, 10, 20, 8, 55, 0));
    const cancel = await request(base, `/api/reservations/${reservationId}/cancel`, {
      method: 'POST',
      token: studentToken,
    });
    assert.equal(cancel.status, 200);
    assert.equal(cancel.json.data.status, 'cancelled');
  });

  await t.test('签到、暂离、返回与结束学习', async () => {
    setNow(new Date(2026, 10, 22, 12, 30, 0));
    const seats = await request(base, '/api/rooms/3/seats?date=2026-11-22&start=13:00&end=15:00', {
      token: studentToken,
    });
    const seat = seats.json.data.seats.find((item) => item.status === 'available');
    const created = await request(base, '/api/reservations', {
      method: 'POST',
      token: studentToken,
      body: { seatId: seat.id, date: '2026-11-22', startTime: '13:00', endTime: '15:00' },
    });
    assert.equal(created.status, 201);

    setNow(new Date(2026, 10, 22, 12, 59, 0));
    const early = await request(base, `/api/reservations/${created.json.data.id}/check-in`, {
      method: 'POST',
      token: studentToken,
    });
    assert.equal(early.status, 409);
    assert.equal(early.json.error.code, 'NOT_STARTED');

    setNow(new Date(2026, 10, 22, 13, 5, 0));
    const checked = await request(base, `/api/reservations/${created.json.data.id}/check-in`, {
      method: 'POST',
      token: studentToken,
    });
    assert.equal(checked.status, 200);
    assert.equal(checked.json.data.status, 'checked_in');

    const leave = await request(base, `/api/reservations/${created.json.data.id}/leave`, {
      method: 'POST',
      token: studentToken,
      body: { minutes: 20 },
    });
    assert.equal(leave.status, 200);
    assert.equal(leave.json.data.canReturn, true);

    const returned = await request(base, `/api/reservations/${created.json.data.id}/return`, {
      method: 'POST',
      token: studentToken,
    });
    assert.equal(returned.status, 200);
    assert.equal(returned.json.data.leaveUntil, null);

    setNow(new Date(2026, 10, 22, 13, 30, 0));
    const checkout = await request(base, `/api/reservations/${created.json.data.id}/check-out`, {
      method: 'POST',
      token: studentToken,
    });
    assert.equal(checkout.status, 200);
    assert.equal(checkout.json.data.status, 'completed');
    assert.ok(checkout.json.data.actualMinutes >= 20);
  });

  await t.test('后台统计、自习室与座位管理', async () => {
    const overview = await request(base, '/api/admin/overview', { token: adminToken });
    assert.equal(overview.status, 200);
    assert.ok(overview.json.data.cards.rooms >= 6);
    assert.ok(overview.json.data.trend.length === 7);

    const created = await request(base, '/api/admin/rooms', {
      method: 'POST',
      token: adminToken,
      body: {
        name: '测试研习室',
        building: '测试楼',
        floor: 2,
        openTime: '08:00',
        closeTime: '20:00',
        description: '自动化测试创建的自习室',
      },
    });
    assert.equal(created.status, 201);
    const roomId = created.json.data.id;

    const batch = await request(base, `/api/admin/rooms/${roomId}/seats/batch`, {
      method: 'POST',
      token: adminToken,
      body: { prefix: 'T', rowCount: 2, colCount: 4 },
    });
    assert.equal(batch.status, 201);
    assert.equal(batch.json.data.added, 8);
    assert.equal(batch.json.data.room.seats.length, 8);

    const seatId = batch.json.data.room.seats[0].id;
    const updatedSeat = await request(base, `/api/admin/seats/${seatId}`, {
      method: 'PATCH',
      token: adminToken,
      body: { type: 'power', enabled: false },
    });
    assert.equal(updatedSeat.status, 200);

    const roomUpdate = await request(base, `/api/admin/rooms/${roomId}`, {
      method: 'PUT',
      token: adminToken,
      body: {
        name: '测试研习室（改造）',
        building: '测试楼',
        floor: 2,
        openTime: '08:00',
        closeTime: '21:00',
        status: 'open',
      },
    });
    assert.equal(roomUpdate.status, 200);
    assert.equal(roomUpdate.json.data.name, '测试研习室（改造）');

    const deleted = await request(base, `/api/admin/rooms/${roomId}`, {
      method: 'DELETE',
      token: adminToken,
    });
    assert.equal(deleted.status, 200);

    const reservations = await request(base, '/api/admin/reservations?page=1&pageSize=10', { token: adminToken });
    assert.equal(reservations.status, 200);
    assert.ok(reservations.json.data.total > 0);

    const feedback = await request(base, '/api/admin/feedback?status=pending', { token: adminToken });
    assert.ok(feedback.json.data.total >= 1);
    const feedbackId = feedback.json.data.items[0].id;
    const replied = await request(base, `/api/admin/feedback/${feedbackId}`, {
      method: 'PATCH',
      token: adminToken,
      body: { status: 'resolved', reply: '已安排工作人员处理，感谢反馈。' },
    });
    assert.equal(replied.status, 200);
  });

});

test('管理员手动解除黑名单', async (t) => {
  const temp = tempDb('release');
  const clock = new Date(2026, 10, 18, 9, 0, 0);
  const { app, base } = await startApp({
    dbPath: temp.dbPath,
    reset: true,
    now: () => clock,
    secret: 'test-secret-release',
  });
  t.after(async () => {
    await app.close();
    fs.rmSync(temp.dir, { recursive: true, force: true });
  });
  const admin = await request(base, '/api/auth/admin-login', {
    method: 'POST',
    body: { username: 'admin', password: adminPassword },
  });
  const adminToken = admin.json.data.token;
  const list = await request(base, '/api/admin/blacklist', { token: adminToken });
  assert.ok(list.json.data.total >= 1);
  const active = list.json.data.items.find((item) => item.statusText === '生效中');
  assert.ok(active);
  const released = await request(base, `/api/admin/blacklist/${active.id}/release`, {
    method: 'POST',
    token: adminToken,
  });
  assert.equal(released.status, 200);
  assert.equal(released.json.data.released, true);
  const after = await request(base, '/api/admin/blacklist', { token: adminToken });
  assert.equal(after.json.data.items.find((item) => item.id === active.id).statusText, '已解除');
});

test('爽约累计触发 24 小时黑名单', async (t) => {
  const temp = tempDb('blacklist');
  let clock = new Date(2026, 10, 18, 7, 30, 0);
  const { app, base } = await startApp({
    dbPath: temp.dbPath,
    reset: true,
    now: () => clock,
    secret: 'test-secret-blacklist',
  });
  t.after(async () => {
    await app.close();
    fs.rmSync(temp.dir, { recursive: true, force: true });
  });

  const admin = await request(base, '/api/auth/admin-login', {
    method: 'POST',
    body: { username: 'admin', password: adminPassword },
  });
  const adminToken = admin.json.data.token;
  const login = await request(base, '/api/auth/wx-login', {
    method: 'POST',
    body: { code: 'mock-code-003', devKey: 'device-student-three' },
  });
  const bound = await request(base, '/api/auth/bind', {
    method: 'POST',
    body: { ticket: login.json.data.bindTicket, studentNo: '2023888888', name: '测试甲' },
  });
  const token = bound.json.data.token;

  const reservations = [];
  for (let index = 0; index < 3; index += 1) {
    const date = `2026-11-${23 + index}`;
    const seats = await request(base, `/api/rooms/4/seats?date=${date}&start=09:00&end=10:00`, { token });
    const seat = seats.json.data.seats.find((item) => item.status === 'available');
    const created = await request(base, '/api/reservations', {
      method: 'POST',
      token,
      body: { seatId: seat.id, date, startTime: '09:00', endTime: '10:00' },
    });
    assert.equal(created.status, 201);
    reservations.push(created.json.data);
  }

  for (let index = 0; index < 3; index += 1) {
    clock = new Date(2026, 10, 23 + index, 9, 16, 0);
    const tasks = await request(base, '/api/admin/tasks/run', {
      method: 'POST',
      token: adminToken,
    });
    assert.equal(tasks.status, 200);
    const history = await request(base, '/api/reservations?type=history', { token });
    const current = history.json.data.find((item) => item.id === reservations[index].id);
    assert.equal(current.status, 'no_show');
  }

  const me = await request(base, '/api/me', { token });
  assert.equal(me.json.data.blacklisted, true);
  assert.ok(me.json.data.blacklistUntil);

  clock = new Date(2026, 10, 26, 8, 30, 0);
  const denied = await request(base, '/api/reservations', {
    method: 'POST',
    token,
    body: { seatId: reservations[0].seatId, date: '2026-11-26', startTime: '14:00', endTime: '16:00' },
  });
  assert.equal(denied.status, 403);
  assert.equal(denied.json.error.code, 'BLACKLISTED');
});
