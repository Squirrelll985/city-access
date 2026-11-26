'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { DatabaseSync } = require('node:sqlite');
const { hashPassword } = require('./auth');
const {
  addDays,
  addMinutes,
  makeOrderNo,
  minutesToTime,
  toDateStr,
  toDateTime,
} = require('./util');

const SCHEMA_PATH = path.join(__dirname, '..', 'database', 'schema.sql');

function openDatabase({ dbPath, reset = false, now = new Date(), adminPassword = process.env.DEMO_ADMIN_PASSWORD } = {}) {
  if (!dbPath) throw new Error('缺少数据库路径');
  if (reset) {
    for (const suffix of ['', '-wal', '-shm']) {
      const target = `${dbPath}${suffix}`;
      if (fs.existsSync(target)) fs.rmSync(target, { force: true });
    }
  }
  fs.mkdirSync(path.dirname(dbPath), { recursive: true });
  const db = new DatabaseSync(dbPath);
  db.exec('PRAGMA journal_mode = WAL;');
  db.exec('PRAGMA busy_timeout = 5000;');
  db.exec('PRAGMA foreign_keys = ON;');
  db.exec(fs.readFileSync(SCHEMA_PATH, 'utf8'));
  if (db.prepare('SELECT COUNT(*) AS count FROM rooms').get().count === 0) {
    if (!adminPassword || adminPassword.length < 12) {
      db.close();
      throw new Error('首次初始化时请设置至少 12 位的 DEMO_ADMIN_PASSWORD');
    }
    const seedAt = typeof now === 'function' ? now() : now;
    seedDatabase(db, seedAt instanceof Date ? seedAt : new Date(seedAt), adminPassword);
  }
  return db;
}

function insertReservation(db, values) {
  const statement = db.prepare(`
    INSERT INTO reservations
      (order_no, user_id, room_id, seat_id, date, start_time, end_time, status,
       note, created_at, checked_in_at, ended_at, actual_minutes)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
  `);
  for (let attempt = 0; attempt < 8; attempt += 1) {
    const orderNo = values.orderNo || makeOrderNo();
    try {
      const result = statement.run(
        orderNo,
        values.userId,
        values.roomId,
        values.seatId,
        values.date,
        values.startTime,
        values.endTime,
        values.status,
        values.note || '',
        values.createdAt || toDateTime(new Date()),
        values.checkedInAt || null,
        values.endedAt || null,
        values.actualMinutes || 0,
      );
      return Number(result.lastInsertRowid);
    } catch (error) {
      if (values.orderNo || !String(error.message).includes('order_no')) throw error;
    }
  }
  throw new Error('无法生成唯一预约单号');
}

function seedDatabase(db, now, adminPassword) {
  const stamp = toDateTime(now);
  const today = toDateStr(now);
  const min = now.getHours() * 60 + now.getMinutes();

  const userRows = [
    [null, '2023010101', '林晓', '13800000001', 'student', null, null],
    [null, '2023010102', '周予安', '13800000002', 'student', null, null],
    [null, '2023010103', '许澄', '13800000003', 'student', null, null],
    ['mock_admin', 'admin', '系统管理员', '', 'admin', hashPassword(adminPassword), null],
  ];
  const insertUser = db.prepare(`
    INSERT INTO users (openid, student_no, name, phone, role, password_hash, blacklist_until, created_at, updated_at)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
  `);
  for (const row of userRows) insertUser.run(...row, stamp, stamp);

  const rooms = [
    ['图书馆三层 A 区', '图书馆', 3, '08:00', '22:00', '靠窗一侧采光充足，桌面配有独立阅读灯，适合长时间阅读。', 'library', 1],
    ['图书馆三层 B 区', '图书馆', 3, '08:00', '22:00', '位于书库东侧，来往人员较少，以安静自习为主。', 'library', 2],
    ['图书馆四层研习室', '图书馆', 4, '09:00', '21:30', '四人隔断桌，适合小组讨论与课程作业，需保持低声交流。', 'seminar', 3],
    ['明德楼 201 自习室', '明德楼', 2, '08:00', '21:00', '公共教学楼内的常规自习室，课后使用方便。', 'teaching', 4],
    ['明德楼 305 自习室', '明德楼', 3, '08:00', '22:00', '座位间距较宽，配有多个电源插座。', 'teaching', 5],
    ['博学楼 102 自习室', '博学楼', 1, '08:30', '21:30', '一层靠里侧，环境安静，适合备考复习。', 'teaching', 6],
  ];
  const roomIds = [];
  const insertRoom = db.prepare(`
    INSERT INTO rooms (name, building, floor, open_time, close_time, description, cover, sort_order, status, created_at, updated_at)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'open', ?, ?)
  `);
  for (const room of rooms) {
    const result = insertRoom.run(...room, stamp, stamp);
    roomIds.push(Number(result.lastInsertRowid));
  }

  const seatLayouts = [
    { prefix: 'A', rows: 4, cols: 8 },
    { prefix: 'B', rows: 4, cols: 8 },
    { prefix: 'C', rows: 3, cols: 6 },
    { prefix: 'D', rows: 4, cols: 6 },
    { prefix: 'E', rows: 5, cols: 6 },
    { prefix: 'F', rows: 4, cols: 6 },
  ];
  const insertSeat = db.prepare(`
    INSERT INTO seats (room_id, seat_no, row_no, col_no, type, enabled)
    VALUES (?, ?, ?, ?, ?, 1)
  `);
  seatLayouts.forEach((layout, roomIndex) => {
    let index = 0;
    for (let row = 1; row <= layout.rows; row += 1) {
      for (let col = 1; col <= layout.cols; col += 1) {
        index += 1;
        const type = col === 1 || col === layout.cols ? 'window' : row === 1 ? 'power' : 'standard';
        insertSeat.run(
          roomIds[roomIndex],
          `${layout.prefix}${String(index).padStart(2, '0')}`,
          row,
          col,
          type,
        );
      }
    }
  });

  const insertFavorite = db.prepare('INSERT INTO favorites (user_id, room_id, created_at) VALUES (?, ?, ?)');
  insertFavorite.run(1, roomIds[0], stamp);
  insertFavorite.run(1, roomIds[2], stamp);

  const findSeat = db.prepare('SELECT id, room_id FROM seats WHERE room_id = ? AND seat_no = ?');
  const seatOf = (roomIndex, seatNo) => findSeat.get(roomIds[roomIndex], seatNo);

  // 当天正在使用的预约，保证首次启动即有可展示的“使用中”状态。
  if (min >= 8 * 60 + 30 && min < 21 * 60 + 30) {
    let startMin = Math.floor(min / 60) * 60;
    startMin = Math.max(startMin, 9 * 60);
    if (startMin > 21 * 60) startMin = 20 * 60;
    const endMin = Math.min(startMin + 120, 22 * 60);
    const seat = seatOf(0, 'A05');
    insertReservation(db, {
      userId: 1,
      roomId: roomIds[0],
      seatId: seat.id,
      date: today,
      startTime: minutesToTime(startMin),
      endTime: minutesToTime(endMin),
      status: 'checked_in',
      createdAt: toDateTime(addMinutes(now, -35)),
      checkedInAt: toDateTime(addMinutes(now, -30)),
      actualMinutes: Math.max(0, min - startMin),
    });
  }

  const futureMin = Math.ceil((min + 60) / 60) * 60;
  if (futureMin + 60 <= 22 * 60) {
    const seat = seatOf(0, 'A06');
    insertReservation(db, {
      userId: 1,
      roomId: roomIds[0],
      seatId: seat.id,
      date: today,
      startTime: minutesToTime(futureMin),
      endTime: minutesToTime(Math.min(futureMin + 120, 22 * 60)),
      status: 'reserved',
      createdAt: toDateTime(addMinutes(now, -10)),
    });
  }

  const tomorrow = toDateStr(addDays(now, 1));
  const futureSeat = seatOf(2, 'C03');
  insertReservation(db, {
    userId: 1,
    roomId: roomIds[2],
    seatId: futureSeat.id,
    date: tomorrow,
    startTime: '14:00',
    endTime: '16:00',
    status: 'reserved',
    createdAt: toDateTime(addMinutes(now, -20)),
  });

  // 历史记录用于个人统计看板和图表。
  const historyPattern = [
    [9, 11, 110], [8, 10, 120], [13, 15, 95], [10, 12, 120],
    [14, 17, 150], [8, 11, 180], [9, 10, 60], [13, 16, 160],
  ];
  historyPattern.forEach((item, index) => {
    const dayOffset = index + 1;
    const roomIndex = index % 3;
    const seatNo = `${seatLayouts[roomIndex].prefix}${String(10 + index).padStart(2, '0')}`;
    const seat = seatOf(roomIndex, seatNo);
    const date = toDateStr(addDays(now, -dayOffset));
    insertReservation(db, {
      userId: 1,
      roomId: roomIds[roomIndex],
      seatId: seat.id,
      date,
      startTime: `${String(item[0]).padStart(2, '0')}:00`,
      endTime: `${String(item[1]).padStart(2, '0')}:00`,
      status: 'completed',
      createdAt: `${date} 07:50:00`,
      checkedInAt: `${date} ${String(item[0]).padStart(2, '0')}:03:00`,
      endedAt: `${date} ${String(item[1]).padStart(2, '0')}:00:00`,
      actualMinutes: item[2],
    });
  });

  // 违规与黑名单样例，便于管理员后台查看完整业务闭环。
  const noShowPlan = [
    { userId: 2, day: 2, roomIndex: 3, seatNo: 'D11' },
    { userId: 2, day: 5, roomIndex: 3, seatNo: 'D12' },
    { userId: 3, day: 1, roomIndex: 4, seatNo: 'E13' },
    { userId: 3, day: 3, roomIndex: 4, seatNo: 'E14' },
    { userId: 3, day: 6, roomIndex: 4, seatNo: 'E15' },
  ];
  const insertViolation = db.prepare(`
    INSERT INTO violations (user_id, reservation_id, type, description, occurred_at)
    VALUES (?, ?, 'no_show', ?, ?)
  `);
  noShowPlan.forEach((plan, index) => {
    const date = toDateStr(addDays(now, -plan.day));
    const seat = seatOf(plan.roomIndex, plan.seatNo);
    const reservationId = insertReservation(db, {
      userId: plan.userId,
      roomId: roomIds[plan.roomIndex],
      seatId: seat.id,
      date,
      startTime: '08:00',
      endTime: '10:00',
      status: 'no_show',
      createdAt: `${date} 07:20:00`,
      endedAt: `${date} 08:20:00`,
      actualMinutes: 0,
    });
    insertViolation.run(
      plan.userId,
      reservationId,
      '预约开始后超过 15 分钟未签到，系统自动释放座位。',
      `${date} 08:20:00`,
    );
    if (index === noShowPlan.length - 1) {
      const endAt = toDateTime(addMinutes(now, 6 * 60));
      db.prepare(`
        INSERT INTO blacklist (user_id, start_at, end_at, reason, status, created_at)
        VALUES (?, ?, ?, ?, 'active', ?)
      `).run(plan.userId, stamp, endAt, '7 天内累计 3 次爽约', stamp);
      db.prepare('UPDATE users SET blacklist_until = ?, updated_at = ? WHERE id = ?')
        .run(endAt, stamp, plan.userId);
    }
  });

  const insertFeedback = db.prepare(`
    INSERT INTO feedback (user_id, room_id, category, content, contact, status, reply, created_at, replied_at)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
  `);
  insertFeedback.run(
    1, roomIds[0], '设施报修',
    'A 区靠窗第二排的阅读灯有时会闪，麻烦检修一下。', '13800000001',
    'processing', '已登记，后勤师傅会在今天下午过去检查。',
    toDateTime(addMinutes(now, -26 * 60)), toDateTime(addMinutes(now, -20 * 60)),
  );
  insertFeedback.run(
    2, roomIds[3], '环境问题',
    '201 教室后排空调声音有点大，建议调低风速。', '',
    'pending', '', toDateTime(addMinutes(now, -3 * 60)), null,
  );
}

module.exports = { openDatabase };
