'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { openDatabase } = require('./db');

const dbPath = process.env.DB_PATH || path.join(__dirname, '..', 'data', 'jingyuan.db');
const reset = process.argv.includes('--reset');

if (reset) {
  for (const suffix of ['', '-wal', '-shm']) {
    const target = `${dbPath}${suffix}`;
    if (fs.existsSync(target)) fs.rmSync(target, { force: true });
  }
}

const db = openDatabase({ dbPath, reset: false });
const counts = {
  rooms: db.prepare('SELECT COUNT(*) AS count FROM rooms').get().count,
  seats: db.prepare('SELECT COUNT(*) AS count FROM seats').get().count,
  users: db.prepare('SELECT COUNT(*) AS count FROM users').get().count,
  reservations: db.prepare('SELECT COUNT(*) AS count FROM reservations').get().count,
};
db.close();

console.log(`数据库已初始化：${dbPath}`);
console.log(`自习室 ${counts.rooms} 间，座位 ${counts.seats} 个，用户 ${counts.users} 人，预约 ${counts.reservations} 条`);
console.log('管理员账号：admin');
