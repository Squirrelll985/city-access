const jwt = require('jsonwebtoken');
const { User } = require('../models');

function getToken(req) {
  const h = req.headers.authorization;
  if (!h || !h.startsWith('Bearer ')) return null;
  return h.slice(7);
}

async function authRequired(req, res, next) {
  try {
    const token = getToken(req);
    if (!token) {
      return res.status(401).json({ code: 401, message: '未登录或令牌缺失', data: null });
    }
    const payload = jwt.verify(token, process.env.JWT_SECRET || 'dev_secret');
    const user = await User.findByPk(payload.uid);
    if (!user) {
      return res.status(401).json({ code: 401, message: '用户不存在', data: null });
    }
    req.user = user;
    next();
  } catch (e) {
    return res.status(401).json({ code: 401, message: '令牌无效或已过期', data: null });
  }
}

function adminOnly(req, res, next) {
  if (!req.user || req.user.role !== 'admin') {
    return res.status(403).json({ code: 403, message: '需要管理员权限', data: null });
  }
  next();
}

module.exports = { authRequired, adminOnly, getToken };
