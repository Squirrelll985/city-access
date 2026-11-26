PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  openid          TEXT UNIQUE,
  student_no      TEXT UNIQUE NOT NULL,
  name            TEXT NOT NULL DEFAULT '',
  phone           TEXT NOT NULL DEFAULT '',
  role            TEXT NOT NULL DEFAULT 'student' CHECK (role IN ('student', 'admin')),
  password_hash   TEXT,
  blacklist_until TEXT,
  created_at      TEXT NOT NULL,
  updated_at      TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS rooms (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  name        TEXT NOT NULL,
  building    TEXT NOT NULL,
  floor       INTEGER NOT NULL,
  open_time   TEXT NOT NULL DEFAULT '08:00',
  close_time  TEXT NOT NULL DEFAULT '22:00',
  description TEXT NOT NULL DEFAULT '',
  cover       TEXT NOT NULL DEFAULT 'library',
  status      TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'closed')),
  sort_order  INTEGER NOT NULL DEFAULT 0,
  created_at  TEXT NOT NULL,
  updated_at  TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS seats (
  id       INTEGER PRIMARY KEY AUTOINCREMENT,
  room_id  INTEGER NOT NULL REFERENCES rooms(id) ON DELETE CASCADE,
  seat_no  TEXT NOT NULL,
  row_no   INTEGER NOT NULL,
  col_no   INTEGER NOT NULL,
  type     TEXT NOT NULL DEFAULT 'standard' CHECK (type IN ('standard', 'window', 'power')),
  enabled  INTEGER NOT NULL DEFAULT 1,
  UNIQUE (room_id, seat_no)
);

CREATE TABLE IF NOT EXISTS reservations (
  id             INTEGER PRIMARY KEY AUTOINCREMENT,
  order_no       TEXT UNIQUE NOT NULL,
  user_id        INTEGER NOT NULL REFERENCES users(id),
  room_id        INTEGER NOT NULL REFERENCES rooms(id),
  seat_id        INTEGER NOT NULL REFERENCES seats(id),
  date           TEXT NOT NULL,
  start_time     TEXT NOT NULL,
  end_time       TEXT NOT NULL,
  status         TEXT NOT NULL DEFAULT 'reserved'
                 CHECK (status IN ('reserved', 'checked_in', 'completed', 'cancelled', 'no_show', 'leave_timeout')),
  note           TEXT NOT NULL DEFAULT '',
  created_at     TEXT NOT NULL,
  checked_in_at  TEXT,
  leave_started_at TEXT,
  leave_until    TEXT,
  ended_at       TEXT,
  actual_minutes INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS violations (
  id             INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id        INTEGER NOT NULL REFERENCES users(id),
  reservation_id INTEGER REFERENCES reservations(id),
  type           TEXT NOT NULL,
  description    TEXT NOT NULL DEFAULT '',
  occurred_at    TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS blacklist (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id     INTEGER NOT NULL REFERENCES users(id),
  start_at    TEXT NOT NULL,
  end_at      TEXT NOT NULL,
  reason      TEXT NOT NULL,
  status      TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'released', 'expired')),
  released_by INTEGER REFERENCES users(id),
  released_at TEXT,
  created_at  TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS favorites (
  user_id    INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  room_id    INTEGER NOT NULL REFERENCES rooms(id) ON DELETE CASCADE,
  created_at TEXT NOT NULL,
  PRIMARY KEY (user_id, room_id)
);

CREATE TABLE IF NOT EXISTS feedback (
  id         INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id    INTEGER NOT NULL REFERENCES users(id),
  room_id    INTEGER REFERENCES rooms(id),
  category   TEXT NOT NULL,
  content    TEXT NOT NULL,
  contact    TEXT NOT NULL DEFAULT '',
  status     TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'processing', 'resolved')),
  reply      TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL,
  replied_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_seats_room ON seats(room_id);
CREATE INDEX IF NOT EXISTS idx_reservation_seat_date ON reservations(seat_id, date, status);
CREATE INDEX IF NOT EXISTS idx_reservation_user ON reservations(user_id, date);
CREATE INDEX IF NOT EXISTS idx_reservation_room_date ON reservations(room_id, date);
CREATE INDEX IF NOT EXISTS idx_violation_user_time ON violations(user_id, occurred_at);
CREATE INDEX IF NOT EXISTS idx_blacklist_user ON blacklist(user_id, status);
CREATE INDEX IF NOT EXISTS idx_feedback_status ON feedback(status, created_at);
