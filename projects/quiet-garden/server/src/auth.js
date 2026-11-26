'use strict';

const crypto = require('node:crypto');

function base64url(input) {
  return Buffer.from(input).toString('base64url');
}

function sign(data, secret) {
  return crypto.createHmac('sha256', secret).update(data).digest('base64url');
}

function issueToken(payload, secret, expiresInSeconds = 7 * 24 * 3600) {
  const body = { ...payload, exp: Math.floor(Date.now() / 1000) + expiresInSeconds };
  const encoded = base64url(JSON.stringify(body));
  return `${encoded}.${sign(encoded, secret)}`;
}

function verifyToken(token, secret) {
  if (!token || !token.includes('.')) return null;
  const [encoded, signature] = token.split('.');
  const expected = sign(encoded, secret);
  if (signature.length !== expected.length) return null;
  if (!crypto.timingSafeEqual(Buffer.from(signature), Buffer.from(expected))) return null;
  try {
    const payload = JSON.parse(Buffer.from(encoded, 'base64url').toString('utf8'));
    if (!payload.exp || payload.exp < Math.floor(Date.now() / 1000)) return null;
    return payload;
  } catch {
    return null;
  }
}

function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const hash = crypto.scryptSync(password, salt, 32).toString('hex');
  return `scrypt$${salt}$${hash}`;
}

function verifyPassword(password, stored) {
  if (!stored || !stored.startsWith('scrypt$')) return false;
  const [, salt, expected] = stored.split('$');
  const actual = crypto.scryptSync(password, salt, 32);
  const expectedBuffer = Buffer.from(expected, 'hex');
  if (actual.length !== expectedBuffer.length) return false;
  return crypto.timingSafeEqual(actual, expectedBuffer);
}

function createBindTicket(openid, secret) {
  return issueToken({ scope: 'bind', openid }, secret, 15 * 60);
}

function readBindTicket(ticket, secret) {
  const payload = verifyToken(ticket, secret);
  if (!payload || payload.scope !== 'bind') return null;
  return payload;
}

function readBearer(headers) {
  const raw = headers.authorization || headers.Authorization || '';
  if (!raw.startsWith('Bearer ')) return '';
  return raw.slice(7).trim();
}

module.exports = {
  createBindTicket,
  hashPassword,
  issueToken,
  readBearer,
  readBindTicket,
  verifyPassword,
  verifyToken,
};
