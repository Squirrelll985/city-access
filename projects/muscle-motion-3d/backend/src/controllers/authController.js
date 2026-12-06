const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { User, OperationLog } = require('../models');

function signUser(user) {
  return jwt.sign(
    { uid: user.id, role: user.role },
    process.env.JWT_SECRET || 'dev_secret',
    { expiresIn: process.env.JWT_EXPIRES_IN || '7d' }
  );
}

async function register(req, res) {
  try {
    const { username, password } = req.body;
    if (!username || !password) {
      return res.status(400).json({ code: 400, message: '用户名与密码必填', data: null });
    }
    const exists = await User.findOne({ where: { username } });
    if (exists) {
      return res.status(409).json({ code: 409, message: '用户名已存在', data: null });
    }
    const hash = await bcrypt.hash(password, 10);
    const user = await User.create({
      username,
      password: hash,
      role: 'user'
    });
    const token = signUser(user);
    return res.json({
      code: 0,
      message: 'ok',
      data: {
        token,
        user: { id: user.id, username: user.username, role: user.role }
      }
    });
  } catch (e) {
    console.error(e);
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function login(req, res) {
  try {
    const { username, password } = req.body;
    if (!username || !password) {
      return res.status(400).json({ code: 400, message: '用户名与密码必填', data: null });
    }
    const user = await User.findOne({ where: { username } });
    if (!user || !(await bcrypt.compare(password, user.password))) {
      return res.status(401).json({ code: 401, message: '用户名或密码错误', data: null });
    }
    const token = signUser(user);
    await OperationLog.create({
      user_id: user.id,
      action_type: 'login',
      action_detail: { username: user.username }
    });
    return res.json({
      code: 0,
      message: 'ok',
      data: {
        token,
        user: { id: user.id, username: user.username, role: user.role }
      }
    });
  } catch (e) {
    console.error(e);
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function me(req, res) {
  return res.json({
    code: 0,
    message: 'ok',
    data: {
      id: req.user.id,
      username: req.user.username,
      role: req.user.role
    }
  });
}

module.exports = { register, login, me };
