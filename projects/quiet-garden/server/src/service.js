'use strict';

const crypto = require('node:crypto');
const {
  ApiError,
  addDays,
  addMinutes,
  combineDateTime,
  diffMinutes,
  isDateString,
  isPhone,
  isStudentNo,
  isTimeString,
  makeOrderNo,
  minutesToTime,
  normalizeText,
  timeToMinutes,
  toDateStr,
  toDateTime,
  toTimeStr,
} = require('./util');
const {
  createBindTicket,
  hashPassword,
  issueToken,
  readBindTicket,
  verifyPassword,
} = require('./auth');

const STATUS_TEXT = {
  reserved: '已预约',
  checked_in: '使用中',
  completed: '已完成',
  cancelled: '已取消',
  no_show: '爽约',
  leave_timeout: '暂离超时',
};

const FEEDBACK_CATEGORIES = ['设施报修', '环境问题', '服务建议', '其他'];

function createService({ db, secret, now, config = {} }) {
  const settings = {
    demoMode: config.demoMode !== false,
    graceMinutes: Number(config.graceMinutes || 15),
    cancelBeforeMinutes: Number(config.cancelBeforeMinutes || 30),
    blacklistHours: Number(config.blacklistHours || 24),
    noShowLimit: Number(config.noShowLimit || 3),
    noShowWindowDays: Number(config.noShowWindowDays || 7),
    maxAdvanceDays: Number(config.maxAdvanceDays || 7),
    maxReserveHours: Number(config.maxReserveHours || 6),
    wechatAppId: config.wechatAppId || process.env.WX_APPID || '',
    wechatSecret: config.wechatSecret || process.env.WX_SECRET || '',
  };
  const clock = typeof now === 'function' ? now : () => new Date();

  const currentTime = () => {
    const value = clock();
    return value instanceof Date ? value : new Date(value);
  };

  function queryUserById(id) {
    return db.prepare('SELECT * FROM users WHERE id = ?').get(id);
  }

  function activeBlacklist(userId) {
    const user = db.prepare('SELECT blacklist_until FROM users WHERE id = ?').get(userId);
    if (!user || !user.blacklist_until) return null;
    if (new Date(user.blacklist_until.replace(' ', 'T')) <= currentTime()) return null;
    return db.prepare(`
      SELECT * FROM blacklist
      WHERE user_id = ? AND status = 'active'
      ORDER BY id DESC LIMIT 1
    `).get(userId) || {
      end_at: user.blacklist_until,
      reason: '存在未解除的预约限制',
    };
  }

  function publicUser(user) {
    if (!user) return null;
    const black = activeBlacklist(user.id);
    return {
      id: user.id,
      studentNo: user.student_no,
      name: user.name,
      phone: user.phone,
      role: user.role,
      blacklisted: Boolean(black),
      blacklistUntil: black ? black.end_at : '',
      blacklistReason: black ? black.reason : '',
      createdAt: user.created_at,
    };
  }

  function issueSession(user) {
    return {
      token: issueToken({ uid: user.id, role: user.role }, secret, 7 * 24 * 3600),
      user: publicUser(user),
    };
  }

  async function exchangeWechatCode(code) {
    if (!settings.wechatAppId || !settings.wechatSecret) return null;
    const url = new URL('https://api.weixin.qq.com/sns/jscode2session');
    url.searchParams.set('appid', settings.wechatAppId);
    url.searchParams.set('secret', settings.wechatSecret);
    url.searchParams.set('js_code', code);
    url.searchParams.set('grant_type', 'authorization_code');
    const response = await fetch(url, { signal: AbortSignal.timeout(8000) });
    const payload = await response.json();
    if (!payload.openid) {
      throw new ApiError(502, 'WECHAT_LOGIN_FAILED', payload.errmsg || '微信登录凭证校验失败');
    }
    return payload.openid;
  }

  async function wxLogin({ code, devKey }) {
    const loginCode = normalizeText(code, 120);
    if (!loginCode) throw new ApiError(400, 'INVALID_CODE', '缺少微信登录凭证');
    let openid = await exchangeWechatCode(loginCode);
    if (!openid) {
      if (!settings.demoMode) {
        throw new ApiError(503, 'WECHAT_NOT_CONFIGURED', '服务端尚未配置微信小程序 AppID');
      }
      const stableKey = normalizeText(devKey, 80) || loginCode;
      openid = `mock_${crypto.createHash('sha256').update(stableKey).digest('hex').slice(0, 24)}`;
    }
    const user = db.prepare('SELECT * FROM users WHERE openid = ?').get(openid);
    if (!user) {
      return {
        needBind: true,
        bindTicket: createBindTicket(openid, secret),
      };
    }
    if (user.role !== 'student') {
      throw new ApiError(403, 'ROLE_NOT_ALLOWED', '该账号不能登录学生端');
    }
    return { needBind: false, ...issueSession(user) };
  }

  function bindStudent({ ticket, studentNo, name }) {
    const payload = readBindTicket(ticket, secret);
    if (!payload) throw new ApiError(401, 'INVALID_TICKET', '绑定凭证已过期，请重新登录');
    const no = normalizeText(studentNo, 20).toUpperCase();
    const realName = normalizeText(name, 20);
    if (!isStudentNo(no)) throw new ApiError(400, 'INVALID_STUDENT_NO', '学号应为 6 至 20 位字母或数字');
    if (realName.length < 2 || !/^[\u4e00-\u9fa5A-Za-z·\s]+$/.test(realName)) {
      throw new ApiError(400, 'INVALID_NAME', '请输入 2 至 20 位真实姓名');
    }
    let user = db.prepare('SELECT * FROM users WHERE openid = ?').get(payload.openid);
    if (user) return issueSession(user);
    user = db.prepare('SELECT * FROM users WHERE student_no = ?').get(no);
    if (user) {
      if (user.openid && user.openid !== payload.openid) {
        throw new ApiError(409, 'STUDENT_NO_BOUND', '该学号已绑定其他微信，请联系管理员处理');
      }
      const stamp = toDateTime(currentTime());
      db.prepare('UPDATE users SET openid = ?, name = ?, updated_at = ? WHERE id = ?')
        .run(payload.openid, realName, stamp, user.id);
      user = queryUserById(user.id);
      return issueSession(user);
    }
    const stamp = toDateTime(currentTime());
    const result = db.prepare(`
      INSERT INTO users (openid, student_no, name, role, created_at, updated_at)
      VALUES (?, ?, ?, 'student', ?, ?)
    `).run(payload.openid, no, realName, stamp, stamp);
    user = queryUserById(Number(result.lastInsertRowid));
    return issueSession(user);
  }

  function adminLogin({ username, password }) {
    const account = normalizeText(username, 40);
    const pwd = String(password || '');
    if (!account || !pwd) throw new ApiError(400, 'INVALID_INPUT', '请输入管理员账号和密码');
    const user = db.prepare('SELECT * FROM users WHERE student_no = ? AND role = ?').get(account, 'admin');
    if (!user || !verifyPassword(pwd, user.password_hash)) {
      throw new ApiError(401, 'INVALID_CREDENTIALS', '账号或密码不正确');
    }
    return issueSession(user);
  }

  function demoLogin({ studentNo }) {
    if (!settings.demoMode) throw new ApiError(403, 'DEMO_DISABLED', '演示登录已关闭');
    const no = normalizeText(studentNo, 20).toUpperCase();
    const user = db.prepare('SELECT * FROM users WHERE student_no = ? AND role = ?').get(no, 'student');
    if (!user) throw new ApiError(404, 'USER_NOT_FOUND', '演示账号不存在');
    return issueSession(user);
  }

  function updateProfile(userId, { name, phone }) {
    const user = queryUserById(userId);
    if (!user) throw new ApiError(404, 'USER_NOT_FOUND', '用户不存在');
    const realName = name === undefined ? user.name : normalizeText(name, 20);
    const phoneValue = phone === undefined ? user.phone : normalizeText(phone, 20);
    if (realName.length < 2 || !/^[\u4e00-\u9fa5A-Za-z·\s]+$/.test(realName)) {
      throw new ApiError(400, 'INVALID_NAME', '请输入 2 至 20 位真实姓名');
    }
    if (!isPhone(phoneValue)) throw new ApiError(400, 'INVALID_PHONE', '手机号格式不正确');
    db.prepare('UPDATE users SET name = ?, phone = ?, updated_at = ? WHERE id = ?')
      .run(realName, phoneValue, toDateTime(currentTime()), userId);
    return publicUser(queryUserById(userId));
  }

  function assertNotBlacklisted(userId) {
    const black = activeBlacklist(userId);
    if (black) {
      throw new ApiError(403, 'BLACKLISTED', `预约功能已暂停，解除时间：${black.end_at.slice(0, 16)}`, {
        blacklistUntil: black.end_at,
      });
    }
  }

  function roomOpenNow(room) {
    const current = currentTime();
    const minutes = current.getHours() * 60 + current.getMinutes();
    return room.status === 'open'
      && minutes >= timeToMinutes(room.open_time)
      && minutes < timeToMinutes(room.close_time);
  }

  function roomRowToView(row, userId, nowDate = currentTime()) {
    const total = db.prepare('SELECT COUNT(*) AS count FROM seats WHERE room_id = ? AND enabled = 1').get(row.id).count;
    const occupied = db.prepare(`
      SELECT COUNT(*) AS count FROM reservations
      WHERE room_id = ? AND date = ? AND status IN ('reserved', 'checked_in')
        AND start_time < ? AND end_time > ?
    `).get(row.id, toDateStr(nowDate), toTimeStr(nowDate), toTimeStr(nowDate)).count;
    const favorite = userId
      ? Boolean(db.prepare('SELECT 1 FROM favorites WHERE user_id = ? AND room_id = ?').get(userId, row.id))
      : false;
    return {
      id: row.id,
      name: row.name,
      building: row.building,
      floor: row.floor,
      openTime: row.open_time,
      closeTime: row.close_time,
      description: row.description,
      cover: row.cover,
      status: row.status,
      openNow: roomOpenNow(row),
      totalSeats: Number(total),
      freeSeats: Math.max(0, Number(total) - Number(occupied)),
      favorite,
    };
  }

  function listRooms(userId, { building = '', openNow = false } = {}) {
    const rows = db.prepare('SELECT * FROM rooms WHERE status = ? ORDER BY sort_order, id').all('open');
    return rows
      .map((row) => roomRowToView(row, userId))
      .filter((row) => (!building || row.building === building))
      .filter((row) => (openNow ? row.openNow : true));
  }

  function getBuildings() {
    return db.prepare('SELECT building, COUNT(*) AS count FROM rooms WHERE status = ? GROUP BY building ORDER BY MIN(sort_order), building')
      .all('open')
      .map((row) => ({ name: row.building, count: Number(row.count) }));
  }

  function getRoom(userId, roomId) {
    const room = db.prepare('SELECT * FROM rooms WHERE id = ?').get(roomId);
    if (!room) throw new ApiError(404, 'ROOM_NOT_FOUND', '自习室不存在');
    return {
      ...roomRowToView(room, userId),
      seatRows: db.prepare('SELECT MAX(row_no) AS rows, MAX(col_no) AS cols FROM seats WHERE room_id = ?')
        .get(roomId),
    };
  }

  function buildSlots(room, date) {
    const current = currentTime();
    const openMin = timeToMinutes(room.open_time);
    const closeMin = timeToMinutes(room.close_time);
    const slots = [];
    const today = toDateStr(current);
    const nowMin = current.getHours() * 60 + current.getMinutes();
    for (let startMin = openMin; startMin + 60 <= closeMin; startMin += 60) {
      const start = minutesToTime(startMin);
      const end = minutesToTime(startMin + 60);
      const isPast = date === today && startMin <= nowMin;
      const dates = date === today ? '今天' : date === toDateStr(addDays(current, 1)) ? '明天' : '';
      slots.push({ start, end, disabled: isPast, label: `${start}-${end}`, dayHint: dates });
    }
    return slots;
  }

  function defaultSelection(room) {
    const current = currentTime();
    const openMin = timeToMinutes(room.open_time);
    const closeMin = timeToMinutes(room.close_time);
    const nowMin = current.getHours() * 60 + current.getMinutes();
    let date = toDateStr(current);
    let startMin = Math.ceil((nowMin + 10) / 60) * 60;
    if (startMin < openMin && nowMin < openMin) startMin = openMin;
    if (startMin + 60 > closeMin) {
      date = toDateStr(addDays(current, 1));
      startMin = openMin;
    }
    const endMin = Math.min(startMin + 120, closeMin);
    return {
      date,
      start: minutesToTime(startMin),
      end: minutesToTime(endMin),
    };
  }

  function listSeats(userId, roomId, { date, start, end } = {}) {
    const room = db.prepare('SELECT * FROM rooms WHERE id = ?').get(roomId);
    if (!room) throw new ApiError(404, 'ROOM_NOT_FOUND', '自习室不存在');
    const fallback = defaultSelection(room);
    const day = isDateString(date) ? date : fallback.date;
    const startTime = isTimeString(start) ? start : fallback.start;
    const endTime = isTimeString(end) ? end : fallback.end;
    if (timeToMinutes(endTime) <= timeToMinutes(startTime)) {
      throw new ApiError(400, 'INVALID_TIME_RANGE', '结束时间必须晚于开始时间');
    }
    if (timeToMinutes(startTime) < timeToMinutes(room.open_time) || timeToMinutes(endTime) > timeToMinutes(room.close_time)) {
      throw new ApiError(400, 'OUT_OF_OPEN_TIME', '所选时段不在自习室开放时间内');
    }
    const seats = db.prepare(`
      SELECT id, seat_no, row_no, col_no, type, enabled
      FROM seats WHERE room_id = ? AND enabled = 1 ORDER BY row_no, col_no
    `).all(roomId);
    const reservations = db.prepare(`
      SELECT r.*, u.name AS user_name FROM reservations r
      JOIN users u ON u.id = r.user_id
      WHERE r.room_id = ? AND r.date = ?
        AND r.status IN ('reserved', 'checked_in')
        AND r.start_time < ? AND r.end_time > ?
      ORDER BY r.id
    `).all(roomId, day, endTime, startTime);
    const bySeat = new Map();
    reservations.forEach((row) => {
      if (!bySeat.has(row.seat_id)) bySeat.set(row.seat_id, row);
    });
    const nowDate = currentTime();
    const nowStamp = toDateTime(nowDate);
    const views = seats.map((seat) => {
      const reservation = bySeat.get(seat.id);
      let status = 'available';
      let mine = false;
      if (reservation) {
        mine = reservation.user_id === userId;
        if (reservation.status === 'checked_in') {
          const onLeave = reservation.leave_until && reservation.leave_until > nowStamp;
          status = onLeave ? 'leave' : 'occupied';
        } else {
          status = 'reserved';
        }
      }
      return {
        id: seat.id,
        seatNo: seat.seat_no,
        row: Number(seat.row_no),
        col: Number(seat.col_no),
        type: seat.type,
        status,
        mine,
        statusText: {
          available: '空闲',
          reserved: '已预约',
          occupied: '使用中',
          leave: '暂离',
        }[status],
      };
    });
    const rows = Number(db.prepare('SELECT MAX(row_no) AS value FROM seats WHERE room_id = ?').get(roomId).value || 0);
    const cols = Number(db.prepare('SELECT MAX(col_no) AS value FROM seats WHERE room_id = ?').get(roomId).value || 0);
    return {
      room: roomRowToView(room, userId),
      date: day,
      start: startTime,
      end: endTime,
      slots: buildSlots(room, day),
      rows,
      cols,
      seats: views,
      notice: '座位状态按所选日期与时段计算；暂离座位将在超时后自动释放。',
    };
  }

  function validateReservationInput(room, seat, { date, startTime, endTime }) {
    if (!isDateString(date)) throw new ApiError(400, 'INVALID_DATE', '预约日期格式不正确');
    if (!isTimeString(startTime) || !isTimeString(endTime)) {
      throw new ApiError(400, 'INVALID_TIME', '预约时间格式不正确');
    }
    const current = currentTime();
    const today = toDateStr(current);
    const maxDate = toDateStr(addDays(current, settings.maxAdvanceDays));
    if (date < today) throw new ApiError(400, 'DATE_IN_PAST', '不能预约已过去的日期');
    if (date > maxDate) throw new ApiError(400, 'DATE_TOO_FAR', `最多可提前 ${settings.maxAdvanceDays} 天预约`);
    const startMin = timeToMinutes(startTime);
    const endMin = timeToMinutes(endTime);
    if (endMin <= startMin) throw new ApiError(400, 'INVALID_TIME_RANGE', '结束时间必须晚于开始时间');
    const duration = endMin - startMin;
    if (duration % 60 !== 0) throw new ApiError(400, 'INVALID_DURATION', '预约时长须为整小时');
    if (duration > settings.maxReserveHours * 60) {
      throw new ApiError(400, 'DURATION_TOO_LONG', `单次预约最长 ${settings.maxReserveHours} 小时`);
    }
    const openMin = timeToMinutes(room.open_time);
    if ((startMin - openMin) % 60 !== 0) {
      throw new ApiError(400, 'ALIGN_TIME', `请按自习室开放时段整点预约（开放时间 ${room.open_time}）`);
    }
    if (startMin < openMin || endMin > timeToMinutes(room.close_time)) {
      throw new ApiError(400, 'OUT_OF_OPEN_TIME', `该自习室开放时间为 ${room.open_time}-${room.close_time}`);
    }
    const startAt = combineDateTime(date, startTime);
    if (startAt <= current) throw new ApiError(400, 'SLOT_STARTED', '该时段已经开始，请选择更晚的时间');
    if (room.status !== 'open') throw new ApiError(409, 'ROOM_CLOSED', '该自习室暂未开放');
    if (!seat || !seat.enabled) throw new ApiError(409, 'SEAT_DISABLED', '该座位已停用，请选择其他座位');
  }

  function assertNoConflict({ seatId, userId, date, startTime, endTime }) {
    const seatConflict = db.prepare(`
      SELECT id, order_no FROM reservations
      WHERE seat_id = ? AND date = ? AND status IN ('reserved', 'checked_in')
        AND start_time < ? AND end_time > ?
      LIMIT 1
    `).get(seatId, date, endTime, startTime);
    if (seatConflict) {
      throw new ApiError(409, 'SEAT_CONFLICT', '该座位在所选时段已被预约，请更换座位或时间');
    }
    const userConflict = db.prepare(`
      SELECT id, order_no FROM reservations
      WHERE user_id = ? AND date = ? AND status IN ('reserved', 'checked_in')
        AND start_time < ? AND end_time > ?
      LIMIT 1
    `).get(userId, date, endTime, startTime);
    if (userConflict) {
      throw new ApiError(409, 'USER_CONFLICT', '你在该时段已有其他预约，不能重复预约');
    }
  }

  function getReservationRow(id) {
    return db.prepare(`
      SELECT r.*, rooms.name AS room_name, rooms.building, rooms.floor,
             rooms.open_time, rooms.close_time,
             seats.seat_no, seats.row_no, seats.col_no,
             users.name AS user_name, users.student_no
      FROM reservations r
      JOIN rooms ON rooms.id = r.room_id
      JOIN seats ON seats.id = r.seat_id
      JOIN users ON users.id = r.user_id
      WHERE r.id = ?
    `).get(id);
  }

  function reservationView(row, viewer) {
    const current = currentTime();
    const startAt = combineDateTime(row.date, row.start_time);
    const endAt = combineDateTime(row.date, row.end_time);
    const cancelDeadline = addMinutes(startAt, -settings.cancelBeforeMinutes);
    const graceDeadline = addMinutes(startAt, settings.graceMinutes);
    const isOwner = viewer && viewer.id === row.user_id;
    const remainingToStart = Math.round((startAt.getTime() - current.getTime()) / 1000);
    let canCancel = row.status === 'reserved' && current <= cancelDeadline;
    const canCheckIn = row.status === 'reserved' && current >= startAt && current <= graceDeadline;
    const activeLeave = row.status === 'checked_in' && Boolean(row.leave_until) && row.leave_until > toDateTime(current);
    const canLeave = row.status === 'checked_in' && current < endAt && !activeLeave;
    const canReturn = row.status === 'checked_in' && activeLeave;
    const canCheckout = row.status === 'checked_in';
    let liveMinutes = Number(row.actual_minutes || 0);
    if (row.status === 'checked_in' && row.checked_in_at) {
      const checkedInAt = new Date(row.checked_in_at.replace(' ', 'T'));
      liveMinutes = diffMinutes(current < endAt ? current : endAt, checkedInAt);
    }
    if (!isOwner) canCancel = false;
    return {
      id: row.id,
      orderNo: row.order_no,
      userId: row.user_id,
      userName: isOwner ? row.user_name : '',
      studentNo: isOwner ? row.student_no : '',
      roomId: row.room_id,
      roomName: row.room_name,
      building: row.building,
      floor: row.floor,
      seatId: row.seat_id,
      seatNo: row.seat_no,
      date: row.date,
      startTime: row.start_time,
      endTime: row.end_time,
      status: row.status,
      statusText: STATUS_TEXT[row.status] || row.status,
      note: row.note,
      createdAt: row.created_at,
      checkedInAt: row.checked_in_at,
      leaveStartedAt: row.leave_started_at,
      leaveUntil: row.leave_until,
      endedAt: row.ended_at,
      actualMinutes: liveMinutes,
      durationMinutes: timeToMinutes(row.end_time) - timeToMinutes(row.start_time),
      cancelDeadline: toDateTime(cancelDeadline),
      graceDeadline: toDateTime(graceDeadline),
      remainingToStart,
      canCancel,
      canCheckIn,
      canLeave,
      canReturn,
      canCheckout,
      leaveRemainingSeconds: activeLeave
        ? Math.max(0, Math.round((new Date(row.leave_until.replace(' ', 'T')).getTime() - current.getTime()) / 1000))
        : 0,
    };
  }

  function createReservation(user, payload) {
    assertNotBlacklisted(user.id);
    const seatId = Number(payload.seatId);
    if (!seatId) throw new ApiError(400, 'INVALID_SEAT', '请选择座位');
    const seat = db.prepare('SELECT * FROM seats WHERE id = ?').get(seatId);
    if (!seat) throw new ApiError(404, 'SEAT_NOT_FOUND', '座位不存在');
    const room = db.prepare('SELECT * FROM rooms WHERE id = ?').get(seat.room_id);
    if (!room) throw new ApiError(404, 'ROOM_NOT_FOUND', '自习室不存在');
    const input = {
      date: String(payload.date || ''),
      startTime: String(payload.startTime || ''),
      endTime: String(payload.endTime || ''),
    };
    validateReservationInput(room, seat, input);
    const stamp = toDateTime(currentTime());
    db.exec('BEGIN IMMEDIATE');
    let reservationId;
    try {
      assertNoConflict({ seatId, userId: user.id, ...input });
      const result = db.prepare(`
        INSERT INTO reservations
          (order_no, user_id, room_id, seat_id, date, start_time, end_time, status, note, created_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, 'reserved', ?, ?)
      `).run(
        makeOrderNo(currentTime()), user.id, room.id, seat.id,
        input.date, input.startTime, input.endTime,
        normalizeText(payload.note, 100), stamp,
      );
      reservationId = Number(result.lastInsertRowid);
      db.exec('COMMIT');
    } catch (error) {
      db.exec('ROLLBACK');
      throw error;
    }
    return reservationView(getReservationRow(reservationId), user);
  }

  function getOwnedReservation(user, id) {
    const row = getReservationRow(Number(id));
    if (!row) throw new ApiError(404, 'RESERVATION_NOT_FOUND', '预约单不存在');
    if (row.user_id !== user.id) throw new ApiError(403, 'FORBIDDEN', '无权操作该预约单');
    return row;
  }

  function cancelReservation(user, id) {
    const row = getOwnedReservation(user, id);
    if (row.status !== 'reserved') throw new ApiError(409, 'STATUS_NOT_ALLOWED', '当前预约状态不能取消');
    const startAt = combineDateTime(row.date, row.start_time);
    const deadline = addMinutes(startAt, -settings.cancelBeforeMinutes);
    if (currentTime() > deadline) {
      throw new ApiError(409, 'CANCEL_TOO_LATE', `距离开场不足 ${settings.cancelBeforeMinutes} 分钟，无法取消`);
    }
    db.prepare('UPDATE reservations SET status = ?, ended_at = ? WHERE id = ?')
      .run('cancelled', toDateTime(currentTime()), row.id);
    return reservationView(getReservationRow(row.id), user);
  }

  function markNoShow(row, when = currentTime()) {
    db.prepare('UPDATE reservations SET status = ?, ended_at = ?, actual_minutes = 0 WHERE id = ?')
      .run('no_show', toDateTime(when), row.id);
    db.prepare(`
      INSERT INTO violations (user_id, reservation_id, type, description, occurred_at)
      VALUES (?, ?, 'no_show', ?, ?)
    `).run(
      row.user_id,
      row.id,
      `预约开始后超过 ${settings.graceMinutes} 分钟未签到，系统自动释放座位。`,
      toDateTime(when),
    );
    const windowStart = toDateTime(addDays(when, -settings.noShowWindowDays));
    const count = db.prepare(`
      SELECT COUNT(*) AS count FROM violations
      WHERE user_id = ? AND type = 'no_show' AND occurred_at >= ?
    `).get(row.user_id, windowStart).count;
    if (count >= settings.noShowLimit) applyBlacklist(row.user_id, when, count);
  }

  function applyBlacklist(userId, when, noShowCount) {
    const endAtDate = addMinutes(when, settings.blacklistHours * 60);
    const endAt = toDateTime(endAtDate);
    const reason = `${settings.noShowWindowDays} 天内累计 ${noShowCount} 次爽约`;
    const existing = db.prepare(`
      SELECT * FROM blacklist WHERE user_id = ? AND status = 'active' ORDER BY id DESC LIMIT 1
    `).get(userId);
    if (existing) {
      if (new Date(existing.end_at.replace(' ', 'T')) < endAtDate) {
        db.prepare('UPDATE blacklist SET end_at = ?, reason = ? WHERE id = ?')
          .run(endAt, reason, existing.id);
      }
    } else {
      db.prepare(`
        INSERT INTO blacklist (user_id, start_at, end_at, reason, status, created_at)
        VALUES (?, ?, ?, ?, 'active', ?)
      `).run(userId, toDateTime(when), endAt, reason, toDateTime(when));
    }
    db.prepare('UPDATE users SET blacklist_until = ?, updated_at = ? WHERE id = ?')
      .run(endAt, toDateTime(when), userId);
  }

  function checkIn(user, id) {
    const row = getOwnedReservation(user, id);
    if (row.status !== 'reserved') throw new ApiError(409, 'STATUS_NOT_ALLOWED', '该预约当前不能签到');
    const startAt = combineDateTime(row.date, row.start_time);
    const endAt = combineDateTime(row.date, row.end_time);
    const current = currentTime();
    if (current < startAt) throw new ApiError(409, 'NOT_STARTED', '预约时段尚未开始');
    if (current > endAt) {
      if (row.status === 'reserved') markNoShow(row, current);
      throw new ApiError(409, 'RESERVATION_EXPIRED', '预约已结束');
    }
    if (current > addMinutes(startAt, settings.graceMinutes)) {
      markNoShow(row, current);
      throw new ApiError(409, 'CHECK_IN_EXPIRED', `已超过 ${settings.graceMinutes} 分钟签到时限，座位已释放`);
    }
    db.prepare('UPDATE reservations SET status = ?, checked_in_at = ? WHERE id = ?')
      .run('checked_in', toDateTime(current), row.id);
    return reservationView(getReservationRow(row.id), user);
  }

  function startLeave(user, id, minutes) {
    const row = getOwnedReservation(user, id);
    if (row.status !== 'checked_in') throw new ApiError(409, 'STATUS_NOT_ALLOWED', '当前不在使用中，无法暂离');
    if (row.leave_until && row.leave_until > toDateTime(currentTime())) {
      throw new ApiError(409, 'LEAVE_ACTIVE', '已处于暂离状态');
    }
    const duration = Number(minutes || 20);
    if (!Number.isInteger(duration) || duration < 5 || duration > 60) {
      throw new ApiError(400, 'INVALID_LEAVE_MINUTES', '暂离时长应为 5 至 60 分钟');
    }
    const current = currentTime();
    const endAt = combineDateTime(row.date, row.end_time);
    const until = addMinutes(current, duration) > endAt ? endAt : addMinutes(current, duration);
    db.prepare('UPDATE reservations SET leave_started_at = ?, leave_until = ? WHERE id = ?')
      .run(toDateTime(current), toDateTime(until), row.id);
    return reservationView(getReservationRow(row.id), user);
  }

  function returnSeat(user, id) {
    const row = getOwnedReservation(user, id);
    if (row.status !== 'checked_in') throw new ApiError(409, 'STATUS_NOT_ALLOWED', '当前不在使用中');
    if (!row.leave_until) throw new ApiError(409, 'NOT_ON_LEAVE', '当前不是暂离状态');
    if (row.leave_until <= toDateTime(currentTime())) {
      markLeaveTimeout(row, currentTime());
      throw new ApiError(409, 'LEAVE_EXPIRED', '暂离已超时，座位已释放');
    }
    db.prepare('UPDATE reservations SET leave_started_at = NULL, leave_until = NULL WHERE id = ?').run(row.id);
    return reservationView(getReservationRow(row.id), user);
  }

  function checkOut(user, id) {
    const row = getOwnedReservation(user, id);
    if (row.status !== 'checked_in') throw new ApiError(409, 'STATUS_NOT_ALLOWED', '当前不在使用中');
    const current = currentTime();
    const checkedInAt = row.checked_in_at ? new Date(row.checked_in_at.replace(' ', 'T')) : current;
    const endAt = combineDateTime(row.date, row.end_time);
    const actual = diffMinutes(current < endAt ? current : endAt, checkedInAt);
    db.prepare(`
      UPDATE reservations SET status = 'completed', ended_at = ?, actual_minutes = ?,
        leave_started_at = NULL, leave_until = NULL WHERE id = ?
    `).run(toDateTime(current), actual, row.id);
    return reservationView(getReservationRow(row.id), user);
  }

  function markLeaveTimeout(row, when = currentTime()) {
    const checkedInAt = row.checked_in_at ? new Date(row.checked_in_at.replace(' ', 'T')) : when;
    const endAt = combineDateTime(row.date, row.end_time);
    const actual = diffMinutes(when < endAt ? when : endAt, checkedInAt);
    db.prepare(`
      UPDATE reservations SET status = 'leave_timeout', ended_at = ?, actual_minutes = ?,
        leave_started_at = NULL, leave_until = NULL WHERE id = ?
    `).run(toDateTime(when), actual, row.id);
    db.prepare(`
      INSERT INTO violations (user_id, reservation_id, type, description, occurred_at)
      VALUES (?, ?, 'leave_timeout', '暂离时间结束仍未返回，座位自动释放。', ?)
    `).run(row.user_id, row.id, toDateTime(when));
  }

  function listMyReservations(userId, { type = 'active' } = {}) {
    const rows = db.prepare(`
      SELECT r.*, rooms.name AS room_name, rooms.building, rooms.floor,
             rooms.open_time, rooms.close_time, seats.seat_no, seats.row_no, seats.col_no,
             users.name AS user_name, users.student_no
      FROM reservations r
      JOIN rooms ON rooms.id = r.room_id
      JOIN seats ON seats.id = r.seat_id
      JOIN users ON users.id = r.user_id
      WHERE r.user_id = ?
      ORDER BY r.date DESC, r.start_time DESC
    `).all(userId);
    const mapped = rows.map((row) => reservationView(row, { id: userId }));
    if (type === 'active') return mapped.filter((row) => ['reserved', 'checked_in'].includes(row.status));
    if (type === 'history') return mapped.filter((row) => !['reserved', 'checked_in'].includes(row.status));
    return mapped;
  }

  function monthStats(userId) {
    const current = currentTime();
    const monthStart = `${current.getFullYear()}-${String(current.getMonth() + 1).padStart(2, '0')}-01`;
    const rows = db.prepare(`
      SELECT * FROM reservations
      WHERE user_id = ? AND date >= ? AND date <= ? AND status != 'cancelled'
      ORDER BY date, start_time
    `).all(userId, monthStart, toDateStr(current));
    let totalMinutes = 0;
    let completedSessions = 0;
    rows.forEach((row) => {
      let minutes = Number(row.actual_minutes || 0);
      if (row.status === 'checked_in' && row.checked_in_at) {
        const checkedInAt = new Date(row.checked_in_at.replace(' ', 'T'));
        const endAt = combineDateTime(row.date, row.end_time);
        minutes = diffMinutes(current < endAt ? current : endAt, checkedInAt);
      }
      if (minutes > 0) {
        totalMinutes += minutes;
        completedSessions += 1;
      }
    });
    const count = rows.length;
    return {
      totalMinutes,
      sessionCount: count,
      completedSessions,
      avgMinutes: completedSessions ? Math.round(totalMinutes / completedSessions) : 0,
      monthLabel: `${current.getFullYear()} 年 ${current.getMonth() + 1} 月`,
    };
  }

  function weeklyChart(userId) {
    const current = currentTime();
    const start = addDays(current, -6);
    const rows = db.prepare(`
      SELECT * FROM reservations
      WHERE user_id = ? AND date >= ? AND date <= ? AND status != 'cancelled'
    `).all(userId, toDateStr(start), toDateStr(current));
    const labels = ['日', '一', '二', '三', '四', '五', '六'];
    const result = [];
    for (let offset = 0; offset < 7; offset += 1) {
      const day = addDays(start, offset);
      const date = toDateStr(day);
      const dayRows = rows.filter((row) => row.date === date);
      let minutes = 0;
      dayRows.forEach((row) => {
        let value = Number(row.actual_minutes || 0);
        if (row.status === 'checked_in' && row.checked_in_at) {
          const checkedInAt = new Date(row.checked_in_at.replace(' ', 'T'));
          const endAt = combineDateTime(row.date, row.end_time);
          value = diffMinutes(current < endAt ? current : endAt, checkedInAt);
        }
        minutes += Math.max(0, value);
      });
      result.push({ date, label: `周${labels[day.getDay()]}`, minutes });
    }
    return result;
  }

  function getStats(userId) {
    return {
      ...monthStats(userId),
      week: weeklyChart(userId),
      blacklist: activeBlacklist(userId),
    };
  }

  function getHome(userId) {
    const user = publicUser(queryUserById(userId));
    const active = listMyReservations(userId, { type: 'active' });
    const current = active.find((row) => row.status === 'checked_in')
      || active.find((row) => row.status === 'reserved')
      || null;
    const favorites = listRooms(userId).filter((room) => room.favorite);
    const recommended = listRooms(userId)
      .filter((room) => room.openNow)
      .sort((a, b) => (b.freeSeats / Math.max(1, b.totalSeats)) - (a.freeSeats / Math.max(1, a.totalSeats)))
      .slice(0, 3);
    return {
      user,
      currentReservation: current,
      favorites,
      recommended,
      stats: getStats(userId),
      activeCount: active.length,
    };
  }

  function toggleFavorite(userId, roomId) {
    const room = db.prepare('SELECT id FROM rooms WHERE id = ?').get(roomId);
    if (!room) throw new ApiError(404, 'ROOM_NOT_FOUND', '自习室不存在');
    const exists = db.prepare('SELECT 1 FROM favorites WHERE user_id = ? AND room_id = ?').get(userId, roomId);
    if (exists) {
      db.prepare('DELETE FROM favorites WHERE user_id = ? AND room_id = ?').run(userId, roomId);
      return { favorite: false };
    }
    db.prepare('INSERT INTO favorites (user_id, room_id, created_at) VALUES (?, ?, ?)')
      .run(userId, roomId, toDateTime(currentTime()));
    return { favorite: true };
  }

  function listFeedback(userId) {
    return db.prepare(`
      SELECT f.*, rooms.name AS room_name FROM feedback f
      LEFT JOIN rooms ON rooms.id = f.room_id
      WHERE f.user_id = ? ORDER BY f.id DESC
    `).all(userId).map((row) => ({
      id: row.id,
      roomId: row.room_id,
      roomName: row.room_name || '未指定',
      category: row.category,
      content: row.content,
      status: row.status,
      statusText: { pending: '待处理', processing: '处理中', resolved: '已解决' }[row.status],
      reply: row.reply,
      createdAt: row.created_at,
      repliedAt: row.replied_at,
    }));
  }

  function createFeedback(userId, payload) {
    const category = normalizeText(payload.category, 20);
    const content = normalizeText(payload.content, 300);
    const contact = normalizeText(payload.contact, 40);
    if (!FEEDBACK_CATEGORIES.includes(category)) throw new ApiError(400, 'INVALID_CATEGORY', '请选择反馈类型');
    if (content.length < 5) throw new ApiError(400, 'CONTENT_TOO_SHORT', '请至少填写 5 个字的反馈内容');
    let roomId = null;
    if (payload.roomId) {
      const room = db.prepare('SELECT id FROM rooms WHERE id = ?').get(Number(payload.roomId));
      if (!room) throw new ApiError(404, 'ROOM_NOT_FOUND', '自习室不存在');
      roomId = room.id;
    }
    db.prepare(`
      INSERT INTO feedback (user_id, room_id, category, content, contact, status, created_at)
      VALUES (?, ?, ?, ?, ?, 'pending', ?)
    `).run(userId, roomId, category, content, contact, toDateTime(currentTime()));
    return listFeedback(userId)[0];
  }

  function expireBlacklists() {
    const current = toDateTime(currentTime());
    db.prepare(`UPDATE blacklist SET status = 'expired' WHERE status = 'active' AND end_at <= ?`).run(current);
    db.prepare(`UPDATE users SET blacklist_until = NULL WHERE blacklist_until IS NOT NULL AND blacklist_until <= ?`).run(current);
  }

  function runTasks() {
    const current = currentTime();
    const stamp = toDateTime(current);
    const result = { noShow: 0, completed: 0, leaveTimeout: 0, expiredBlacklist: 0 };
    const checkedIn = db.prepare(`
      SELECT * FROM reservations WHERE status = 'checked_in'
    `).all();
    checkedIn.forEach((row) => {
      const endAt = combineDateTime(row.date, row.end_time);
      if (row.leave_until && row.leave_until <= stamp) {
        markLeaveTimeout(row, current);
        result.leaveTimeout += 1;
      } else if (endAt <= current) {
        const checkedInAt = row.checked_in_at ? new Date(row.checked_in_at.replace(' ', 'T')) : endAt;
        const actual = diffMinutes(endAt, checkedInAt);
        db.prepare(`
          UPDATE reservations SET status = 'completed', ended_at = ?, actual_minutes = ?,
            leave_started_at = NULL, leave_until = NULL WHERE id = ?
        `).run(stamp, actual, row.id);
        result.completed += 1;
      }
    });
    const reserved = db.prepare(`
      SELECT * FROM reservations WHERE status = 'reserved'
    `).all();
    reserved.forEach((row) => {
      const startAt = combineDateTime(row.date, row.start_time);
      const deadline = addMinutes(startAt, settings.graceMinutes);
      if (deadline <= current) {
        markNoShow(row, current);
        result.noShow += 1;
      }
    });
    const before = db.prepare(`SELECT COUNT(*) AS count FROM blacklist WHERE status = 'active'`).get().count;
    expireBlacklists();
    const after = db.prepare(`SELECT COUNT(*) AS count FROM blacklist WHERE status = 'active'`).get().count;
    result.expiredBlacklist = Number(before) - Number(after);
    return result;
  }

  function requireRoom(roomId) {
    const room = db.prepare('SELECT * FROM rooms WHERE id = ?').get(Number(roomId));
    if (!room) throw new ApiError(404, 'ROOM_NOT_FOUND', '自习室不存在');
    return room;
  }

  function adminOverview() {
    const current = currentTime();
    const today = toDateStr(current);
    const count = (sql, ...params) => Number(db.prepare(sql).get(...params).count);
    const activeBlack = count(`
      SELECT COUNT(*) AS count FROM users WHERE blacklist_until IS NOT NULL AND blacklist_until > ?
    `, toDateTime(current));
    const trend = [];
    for (let offset = 6; offset >= 0; offset -= 1) {
      const day = addDays(current, -offset);
      const date = toDateStr(day);
      trend.push({
        date,
        label: `${day.getMonth() + 1}/${day.getDate()}`,
        count: count('SELECT COUNT(*) AS count FROM reservations WHERE date = ?', date),
      });
    }
    const buildings = db.prepare(`
      SELECT rooms.building,
             COUNT(DISTINCT rooms.id) AS rooms,
             COUNT(seats.id) AS seats
      FROM rooms LEFT JOIN seats ON seats.room_id = rooms.id
      GROUP BY rooms.building ORDER BY rooms.building
    `).all().map((row) => ({
      building: row.building,
      rooms: Number(row.rooms),
      seats: Number(row.seats),
    }));
    const recent = db.prepare(`
      SELECT r.*, rooms.name AS room_name, seats.seat_no, users.name AS user_name, users.student_no
      FROM reservations r
      JOIN rooms ON rooms.id = r.room_id
      JOIN seats ON seats.id = r.seat_id
      JOIN users ON users.id = r.user_id
      ORDER BY r.id DESC LIMIT 8
    `).all().map((row) => ({
      id: row.id,
      orderNo: row.order_no,
      userName: row.user_name,
      studentNo: row.student_no,
      roomName: row.room_name,
      seatNo: row.seat_no,
      date: row.date,
      startTime: row.start_time,
      endTime: row.end_time,
      status: row.status,
      statusText: STATUS_TEXT[row.status],
    }));
    return {
      cards: {
        students: count(`SELECT COUNT(*) AS count FROM users WHERE role = 'student'`),
        rooms: count('SELECT COUNT(*) AS count FROM rooms'),
        seats: count('SELECT COUNT(*) AS count FROM seats WHERE enabled = 1'),
        todayReservations: count('SELECT COUNT(*) AS count FROM reservations WHERE date = ?', today),
        todayCheckIns: count(`SELECT COUNT(*) AS count FROM reservations WHERE date = ? AND checked_in_at IS NOT NULL`, today),
        noShow7d: count(`
          SELECT COUNT(*) AS count FROM violations
          WHERE type = 'no_show' AND occurred_at >= ?
        `, toDateTime(addDays(current, -7))),
        blacklist: activeBlack,
        pendingFeedback: count(`SELECT COUNT(*) AS count FROM feedback WHERE status = 'pending'`),
      },
      trend,
      buildings,
      recent,
      serverTime: toDateTime(current),
    };
  }

  function adminListRooms() {
    return db.prepare(`
      SELECT rooms.*,
             (SELECT COUNT(*) FROM seats WHERE room_id = rooms.id) AS seat_count,
             (SELECT COUNT(*) FROM seats WHERE room_id = rooms.id AND enabled = 1) AS enabled_seats
      FROM rooms ORDER BY sort_order, id
    `).all().map((row) => ({
      id: row.id,
      name: row.name,
      building: row.building,
      floor: row.floor,
      openTime: row.open_time,
      closeTime: row.close_time,
      description: row.description,
      cover: row.cover,
      status: row.status,
      sortOrder: row.sort_order,
      seatCount: Number(row.seat_count),
      enabledSeats: Number(row.enabled_seats),
    }));
  }

  function validateRoomPayload(payload) {
    const name = normalizeText(payload.name, 40);
    const building = normalizeText(payload.building, 20);
    const floor = Number(payload.floor);
    const openTime = String(payload.openTime || '');
    const closeTime = String(payload.closeTime || '');
    if (name.length < 2) throw new ApiError(400, 'INVALID_NAME', '自习室名称至少 2 个字');
    if (!building) throw new ApiError(400, 'INVALID_BUILDING', '请填写楼宇');
    if (!Number.isInteger(floor) || floor < 1 || floor > 30) throw new ApiError(400, 'INVALID_FLOOR', '楼层应为 1 至 30 的整数');
    if (!isTimeString(openTime) || !isTimeString(closeTime)) throw new ApiError(400, 'INVALID_TIME', '开放时间格式不正确');
    if (timeToMinutes(closeTime) - timeToMinutes(openTime) < 60) {
      throw new ApiError(400, 'INVALID_TIME_RANGE', '开放时间至少需要 1 小时');
    }
    return {
      name,
      building,
      floor,
      openTime,
      closeTime,
      description: normalizeText(payload.description, 200),
      cover: ['library', 'seminar', 'teaching'].includes(payload.cover) ? payload.cover : 'library',
      status: payload.status === 'closed' ? 'closed' : 'open',
      sortOrder: Number(payload.sortOrder) || 0,
    };
  }

  function adminSaveRoom(payload, roomId = null) {
    const data = validateRoomPayload(payload);
    const stamp = toDateTime(currentTime());
    if (roomId) {
      requireRoom(roomId);
      db.prepare(`
        UPDATE rooms SET name = ?, building = ?, floor = ?, open_time = ?, close_time = ?,
          description = ?, cover = ?, status = ?, sort_order = ?, updated_at = ? WHERE id = ?
      `).run(data.name, data.building, data.floor, data.openTime, data.closeTime,
        data.description, data.cover, data.status, data.sortOrder, stamp, Number(roomId));
      return adminListRooms().find((room) => room.id === Number(roomId));
    }
    const result = db.prepare(`
      INSERT INTO rooms (name, building, floor, open_time, close_time, description, cover, status, sort_order, created_at, updated_at)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `).run(data.name, data.building, data.floor, data.openTime, data.closeTime,
      data.description, data.cover, data.status, data.sortOrder, stamp, stamp);
    return adminListRooms().find((room) => room.id === Number(result.lastInsertRowid));
  }

  function adminDeleteRoom(roomId) {
    requireRoom(roomId);
    const count = db.prepare('SELECT COUNT(*) AS count FROM reservations WHERE room_id = ?').get(roomId).count;
    if (count > 0) throw new ApiError(409, 'ROOM_IN_USE', '该自习室已有预约记录，建议将其状态改为停用，而不是删除');
    db.prepare('DELETE FROM rooms WHERE id = ?').run(roomId);
    return { deleted: true };
  }

  function adminSeats(roomId) {
    const room = requireRoom(roomId);
    const seats = db.prepare(`
      SELECT s.*,
        (SELECT COUNT(*) FROM reservations r WHERE r.seat_id = s.id AND r.status IN ('reserved', 'checked_in')) AS active_count
      FROM seats s WHERE s.room_id = ? ORDER BY s.row_no, s.col_no
    `).all(roomId);
    return {
      room: { id: room.id, name: room.name, openTime: room.open_time, closeTime: room.close_time },
      seats: seats.map((seat) => ({
        id: seat.id,
        seatNo: seat.seat_no,
        row: Number(seat.row_no),
        col: Number(seat.col_no),
        type: seat.type,
        enabled: Boolean(seat.enabled),
        activeCount: Number(seat.active_count),
      })),
    };
  }

  function adminBatchSeats(roomId, payload) {
    const room = requireRoom(roomId);
    const prefix = normalizeText(payload.prefix || 'A', 2).toUpperCase();
    if (!/^[A-Z]{1,2}$/.test(prefix)) throw new ApiError(400, 'INVALID_PREFIX', '座位前缀应为 1 至 2 位字母');
    const rowCount = Number(payload.rowCount);
    const colCount = Number(payload.colCount);
    if (!Number.isInteger(rowCount) || rowCount < 1 || rowCount > 10) throw new ApiError(400, 'INVALID_ROWS', '新增行数应为 1 至 10');
    if (!Number.isInteger(colCount) || colCount < 1 || colCount > 12) throw new ApiError(400, 'INVALID_COLS', '每行座位数应为 1 至 12');
    if (rowCount * colCount > 100) throw new ApiError(400, 'TOO_MANY_SEATS', '单次最多添加 100 个座位');
    const maxRow = Number(db.prepare('SELECT MAX(row_no) AS value FROM seats WHERE room_id = ?').get(roomId).value || 0);
    const seatCount = Number(db.prepare('SELECT COUNT(*) AS count FROM seats WHERE room_id = ?').get(roomId).count);
    let serial = seatCount;
    const insert = db.prepare(`
      INSERT INTO seats (room_id, seat_no, row_no, col_no, type, enabled) VALUES (?, ?, ?, ?, ?, 1)
    `);
    db.exec('BEGIN IMMEDIATE');
    try {
      for (let row = 1; row <= rowCount; row += 1) {
        for (let col = 1; col <= colCount; col += 1) {
          serial += 1;
          const type = col === 1 || col === colCount ? 'window' : 'standard';
          insert.run(room.id, `${prefix}${String(serial).padStart(2, '0')}`, maxRow + row, col, type);
        }
      }
      db.exec('COMMIT');
    } catch (error) {
      db.exec('ROLLBACK');
      throw error;
    }
    return { added: rowCount * colCount, room: adminSeats(roomId) };
  }

  function adminUpdateSeat(seatId, payload) {
    const seat = db.prepare('SELECT * FROM seats WHERE id = ?').get(Number(seatId));
    if (!seat) throw new ApiError(404, 'SEAT_NOT_FOUND', '座位不存在');
    const seatNo = payload.seatNo === undefined ? seat.seat_no : normalizeText(payload.seatNo, 10).toUpperCase();
    if (!/^[A-Z]{1,2}\d{1,3}$/.test(seatNo)) throw new ApiError(400, 'INVALID_SEAT_NO', '座位编号示例：A01');
    const type = ['standard', 'window', 'power'].includes(payload.type) ? payload.type : seat.type;
    const enabled = payload.enabled === undefined ? seat.enabled : (payload.enabled ? 1 : 0);
    const duplicate = db.prepare('SELECT id FROM seats WHERE room_id = ? AND seat_no = ? AND id != ?')
      .get(seat.room_id, seatNo, seat.id);
    if (duplicate) throw new ApiError(409, 'SEAT_NO_EXISTS', '同一自习室内座位编号不能重复');
    db.prepare('UPDATE seats SET seat_no = ?, type = ?, enabled = ? WHERE id = ?')
      .run(seatNo, type, enabled, seat.id);
    return { updated: true };
  }

  function adminDeleteSeat(seatId) {
    const seat = db.prepare('SELECT * FROM seats WHERE id = ?').get(Number(seatId));
    if (!seat) throw new ApiError(404, 'SEAT_NOT_FOUND', '座位不存在');
    const count = db.prepare('SELECT COUNT(*) AS count FROM reservations WHERE seat_id = ?').get(seat.id).count;
    if (count > 0) throw new ApiError(409, 'SEAT_HAS_RESERVATIONS', '该座位已有预约记录，建议停用而不是删除');
    db.prepare('DELETE FROM seats WHERE id = ?').run(seat.id);
    return { deleted: true };
  }

  function pagination(query) {
    const page = Math.max(1, Number(query.page) || 1);
    const pageSize = Math.min(100, Math.max(5, Number(query.pageSize) || 15));
    return { page, pageSize, offset: (page - 1) * pageSize };
  }

  function adminReservations(query = {}) {
    const { page, pageSize, offset } = pagination(query);
    const conditions = [];
    const params = [];
    if (isDateString(query.date)) {
      conditions.push('r.date = ?');
      params.push(query.date);
    }
    if (query.status && STATUS_TEXT[query.status]) {
      conditions.push('r.status = ?');
      params.push(query.status);
    }
    if (query.keyword) {
      conditions.push('(users.name LIKE ? OR users.student_no LIKE ? OR r.order_no LIKE ? OR seats.seat_no LIKE ?)');
      const keyword = `%${normalizeText(query.keyword, 30)}%`;
      params.push(keyword, keyword, keyword, keyword);
    }
    const where = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';
    const total = Number(db.prepare(`
      SELECT COUNT(*) AS count FROM reservations r
      JOIN users ON users.id = r.user_id
      JOIN seats ON seats.id = r.seat_id
      JOIN rooms ON rooms.id = r.room_id ${where}
    `).get(...params).count);
    const rows = db.prepare(`
      SELECT r.*, users.name AS user_name, users.student_no, seats.seat_no,
             rooms.name AS room_name, rooms.building
      FROM reservations r
      JOIN users ON users.id = r.user_id
      JOIN seats ON seats.id = r.seat_id
      JOIN rooms ON rooms.id = r.room_id
      ${where}
      ORDER BY r.date DESC, r.start_time DESC, r.id DESC
      LIMIT ? OFFSET ?
    `).all(...params, pageSize, offset);
    return {
      total,
      page,
      pageSize,
      pages: Math.ceil(total / pageSize),
      items: rows.map((row) => ({
        id: row.id,
        orderNo: row.order_no,
        userName: row.user_name,
        studentNo: row.student_no,
        roomName: row.room_name,
        building: row.building,
        seatNo: row.seat_no,
        date: row.date,
        startTime: row.start_time,
        endTime: row.end_time,
        status: row.status,
        statusText: STATUS_TEXT[row.status],
        createdAt: row.created_at,
        actualMinutes: Number(row.actual_minutes || 0),
      })),
    };
  }

  function adminViolations(query = {}) {
    const { page, pageSize, offset } = pagination(query);
    const conditions = [];
    const params = [];
    if (query.type) {
      conditions.push('v.type = ?');
      params.push(query.type);
    }
    const where = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';
    const total = Number(db.prepare(`SELECT COUNT(*) AS count FROM violations v ${where}`).get(...params).count);
    const rows = db.prepare(`
      SELECT v.*, users.name AS user_name, users.student_no,
             r.order_no, r.date, r.start_time, r.end_time, rooms.name AS room_name, seats.seat_no
      FROM violations v
      JOIN users ON users.id = v.user_id
      LEFT JOIN reservations r ON r.id = v.reservation_id
      LEFT JOIN rooms ON rooms.id = r.room_id
      LEFT JOIN seats ON seats.id = r.seat_id
      ${where}
      ORDER BY v.occurred_at DESC, v.id DESC LIMIT ? OFFSET ?
    `).all(...params, pageSize, offset);
    return {
      total,
      page,
      pageSize,
      pages: Math.ceil(total / pageSize),
      items: rows.map((row) => ({
        id: row.id,
        userName: row.user_name,
        studentNo: row.student_no,
        type: row.type,
        typeText: row.type === 'no_show' ? '爽约' : row.type === 'leave_timeout' ? '暂离超时' : row.type,
        description: row.description,
        occurredAt: row.occurred_at,
        orderNo: row.order_no,
        date: row.date,
        roomName: row.room_name,
        seatNo: row.seat_no,
      })),
    };
  }

  function adminBlacklist(query = {}) {
    const { page, pageSize, offset } = pagination(query);
    const total = Number(db.prepare('SELECT COUNT(*) AS count FROM blacklist').get().count);
    const rows = db.prepare(`
      SELECT b.*, users.name AS user_name, users.student_no,
             admin.name AS released_by_name
      FROM blacklist b
      JOIN users ON users.id = b.user_id
      LEFT JOIN users admin ON admin.id = b.released_by
      ORDER BY b.id DESC LIMIT ? OFFSET ?
    `).all(pageSize, offset);
    const current = toDateTime(currentTime());
    return {
      total,
      page,
      pageSize,
      pages: Math.ceil(total / pageSize),
      items: rows.map((row) => ({
        id: row.id,
        userId: row.user_id,
        userName: row.user_name,
        studentNo: row.student_no,
        startAt: row.start_at,
        endAt: row.end_at,
        reason: row.reason,
        status: row.status === 'active' && row.end_at <= current ? 'expired' : row.status,
        statusText: row.status === 'released' ? '已解除' : (row.status === 'active' && row.end_at > current ? '生效中' : '已到期'),
        releasedByName: row.released_by_name || '',
        releasedAt: row.released_at,
      })),
    };
  }

  function releaseBlacklist(adminId, id) {
    const row = db.prepare('SELECT * FROM blacklist WHERE id = ?').get(Number(id));
    if (!row) throw new ApiError(404, 'BLACKLIST_NOT_FOUND', '黑名单记录不存在');
    if (row.status !== 'active') throw new ApiError(409, 'BLACKLIST_NOT_ACTIVE', '该记录当前不是生效状态');
    const stamp = toDateTime(currentTime());
    db.prepare(`
      UPDATE blacklist SET status = 'released', released_by = ?, released_at = ? WHERE id = ?
    `).run(adminId, stamp, row.id);
    const other = db.prepare(`
      SELECT end_at FROM blacklist WHERE user_id = ? AND status = 'active' ORDER BY end_at DESC LIMIT 1
    `).get(row.user_id);
    db.prepare('UPDATE users SET blacklist_until = ?, updated_at = ? WHERE id = ?')
      .run(other ? other.end_at : null, stamp, row.user_id);
    return { released: true };
  }

  function adminFeedback(query = {}) {
    const { page, pageSize, offset } = pagination(query);
    const conditions = [];
    const params = [];
    if (query.status) {
      conditions.push('f.status = ?');
      params.push(query.status);
    }
    const where = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';
    const total = Number(db.prepare(`SELECT COUNT(*) AS count FROM feedback f ${where}`).get(...params).count);
    const rows = db.prepare(`
      SELECT f.*, users.name AS user_name, users.student_no, rooms.name AS room_name
      FROM feedback f
      JOIN users ON users.id = f.user_id
      LEFT JOIN rooms ON rooms.id = f.room_id
      ${where}
      ORDER BY CASE f.status WHEN 'pending' THEN 0 WHEN 'processing' THEN 1 ELSE 2 END, f.id DESC
      LIMIT ? OFFSET ?
    `).all(...params, pageSize, offset);
    return {
      total,
      page,
      pageSize,
      pages: Math.ceil(total / pageSize),
      items: rows.map((row) => ({
        id: row.id,
        userName: row.user_name,
        studentNo: row.student_no,
        roomName: row.room_name || '未指定',
        category: row.category,
        content: row.content,
        contact: row.contact,
        status: row.status,
        statusText: { pending: '待处理', processing: '处理中', resolved: '已解决' }[row.status],
        reply: row.reply,
        createdAt: row.created_at,
        repliedAt: row.replied_at,
      })),
    };
  }

  function updateFeedback(adminId, id, payload) {
    const row = db.prepare('SELECT * FROM feedback WHERE id = ?').get(Number(id));
    if (!row) throw new ApiError(404, 'FEEDBACK_NOT_FOUND', '反馈不存在');
    const status = ['pending', 'processing', 'resolved'].includes(payload.status) ? payload.status : row.status;
    const reply = payload.reply === undefined ? row.reply : normalizeText(payload.reply, 300);
    const repliedAt = reply && reply !== row.reply ? toDateTime(currentTime()) : row.replied_at;
    db.prepare('UPDATE feedback SET status = ?, reply = ?, replied_at = ? WHERE id = ?')
      .run(status, reply, repliedAt, row.id);
    return { updated: true };
  }

  return {
    settings,
    activeBlacklist,
    adminBatchSeats,
    adminBlacklist,
    adminDeleteRoom,
    adminDeleteSeat,
    adminFeedback,
    adminListRooms,
    adminOverview,
    adminReservations,
    adminSaveRoom,
    adminSeats,
    adminUpdateSeat,
    adminViolations,
    adminLogin,
    bindStudent,
    cancelReservation,
    checkIn,
    checkOut,
    createFeedback,
    createReservation,
    currentTime,
    demoLogin,
    getBuildings,
    getHome,
    getRoom,
    getStats,
    listFeedback,
    listMyReservations,
    listRooms,
    listSeats,
    publicUser,
    queryUserById,
    releaseBlacklist,
    returnSeat,
    runTasks,
    startLeave,
    toggleFavorite,
    updateFeedback,
    updateProfile,
    wxLogin,
  };
}

module.exports = { createService, STATUS_TEXT, FEEDBACK_CATEGORIES };
