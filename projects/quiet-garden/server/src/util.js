'use strict';

const crypto = require('node:crypto');

const pad = (value) => String(value).padStart(2, '0');

function toDateStr(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

function toDateTime(date) {
  return `${toDateStr(date)} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

function toTimeStr(date) {
  return `${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function isDateString(value) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(String(value || ''))) return false;
  const [year, month, day] = value.split('-').map(Number);
  const date = new Date(year, month - 1, day);
  return date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day;
}

function isTimeString(value) {
  if (!/^\d{2}:\d{2}$/.test(String(value || ''))) return false;
  const [hour, minute] = value.split(':').map(Number);
  return hour >= 0 && hour <= 23 && minute >= 0 && minute <= 59;
}

function timeToMinutes(value) {
  if (!isTimeString(value)) throw new Error(`非法时间：${value}`);
  const [hour, minute] = value.split(':').map(Number);
  return hour * 60 + minute;
}

function minutesToTime(value) {
  const minutes = ((value % 1440) + 1440) % 1440;
  return `${pad(Math.floor(minutes / 60))}:${pad(minutes % 60)}`;
}

function combineDateTime(dateStr, timeStr) {
  const [year, month, day] = dateStr.split('-').map(Number);
  const [hour, minute] = timeStr.split(':').map(Number);
  return new Date(year, month - 1, day, hour, minute, 0, 0);
}

function diffMinutes(later, earlier) {
  return Math.max(0, Math.round((later.getTime() - earlier.getTime()) / 60000));
}

function addMinutes(date, minutes) {
  return new Date(date.getTime() + minutes * 60000);
}

function addDays(date, days) {
  const copy = new Date(date.getTime());
  copy.setDate(copy.getDate() + days);
  return copy;
}

function compareDatePart(date, dateStr) {
  return toDateStr(date) === dateStr;
}

function randomDigits(length = 4) {
  return String(crypto.randomInt(0, 10 ** length)).padStart(length, '0');
}

function makeOrderNo(date = new Date()) {
  const stamp = `${toDateStr(date).replace(/-/g, '')}${pad(date.getHours())}${pad(date.getMinutes())}${pad(date.getSeconds())}`;
  return `JY${stamp}${randomDigits(3)}`;
}

function normalizeText(value, maxLength = 200) {
  return String(value == null ? '' : value).trim().slice(0, maxLength);
}

function isPhone(value) {
  return !value || /^1[3-9]\d{9}$/.test(value);
}

function isStudentNo(value) {
  return /^[A-Za-z0-9]{6,20}$/.test(value);
}

function formatWeekday(dateStr) {
  const [year, month, day] = dateStr.split('-').map(Number);
  return '日一二三四五六'[new Date(year, month - 1, day).getDay()];
}

function timeSlots(openTime, closeTime, step = 60) {
  const slots = [];
  const start = timeToMinutes(openTime);
  const end = timeToMinutes(closeTime);
  for (let cursor = start; cursor < end; cursor += step) {
    const next = Math.min(cursor + step, end);
    slots.push({ start: minutesToTime(cursor), end: minutesToTime(next) });
  }
  return slots;
}

class ApiError extends Error {
  constructor(status, code, message, extra = {}) {
    super(message);
    this.status = status;
    this.code = code;
    this.extra = extra;
  }
}

module.exports = {
  ApiError,
  addDays,
  addMinutes,
  combineDateTime,
  compareDatePart,
  diffMinutes,
  formatWeekday,
  isDateString,
  isPhone,
  isStudentNo,
  isTimeString,
  makeOrderNo,
  minutesToTime,
  normalizeText,
  timeSlots,
  timeToMinutes,
  toDateStr,
  toDateTime,
  toTimeStr,
};
