const { OperationLog } = require('../models');
const { Op } = require('sequelize');

async function list(req, res) {
  try {
    const page = Math.max(1, parseInt(req.query.page, 10) || 1);
    const pageSize = Math.min(200, Math.max(1, parseInt(req.query.pageSize, 10) || 30));
    const { action_type, from, to } = req.query;
    const where = {};
    if (action_type) where.action_type = action_type;
    if (from || to) {
      where.created_at = {};
      if (from) where.created_at[Op.gte] = new Date(from);
      if (to) where.created_at[Op.lte] = new Date(to);
    }
    if (req.user.role !== 'admin') {
      where.user_id = req.user.id;
    }
    const { count, rows } = await OperationLog.findAndCountAll({
      where,
      offset: (page - 1) * pageSize,
      limit: pageSize,
      order: [['created_at', 'DESC']]
    });
    return res.json({
      code: 0,
      message: 'ok',
      data: { list: rows, total: count, page, pageSize }
    });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function create(req, res) {
  try {
    const { action_type, action_detail } = req.body;
    if (!action_type) {
      return res.status(400).json({ code: 400, message: 'action_type 必填', data: null });
    }
    const row = await OperationLog.create({
      user_id: req.user ? req.user.id : null,
      action_type,
      action_detail: action_detail ?? null
    });
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

module.exports = { list, create };
