const { MuscleModel } = require('../models');
const { Op } = require('sequelize');

async function list(req, res) {
  try {
    const page = Math.max(1, parseInt(req.query.page, 10) || 1);
    const pageSize = Math.min(100, Math.max(1, parseInt(req.query.pageSize, 10) || 20));
    const { type, keyword } = req.query;
    const where = {};
    if (type) where.type = type;
    if (keyword) {
      where.name = { [Op.like]: `%${keyword}%` };
    }
    const { count, rows } = await MuscleModel.findAndCountAll({
      where,
      offset: (page - 1) * pageSize,
      limit: pageSize,
      order: [['id', 'DESC']]
    });
    return res.json({
      code: 0,
      message: 'ok',
      data: { list: rows, total: count, page, pageSize }
    });
  } catch (e) {
    console.error(e);
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function getOne(req, res) {
  try {
    const row = await MuscleModel.findByPk(req.params.id);
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function create(req, res) {
  try {
    const { name, model_path, type, description } = req.body;
    if (!name || !model_path) {
      return res.status(400).json({ code: 400, message: 'name 与 model_path 必填', data: null });
    }
    const row = await MuscleModel.create({
      name,
      model_path,
      type: type || 'full_body',
      description: description || null
    });
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function update(req, res) {
  try {
    const row = await MuscleModel.findByPk(req.params.id);
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    const { name, model_path, type, description } = req.body;
    if (name !== undefined) row.name = name;
    if (model_path !== undefined) row.model_path = model_path;
    if (type !== undefined) row.type = type;
    if (description !== undefined) row.description = description;
    await row.save();
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function remove(req, res) {
  try {
    const row = await MuscleModel.findByPk(req.params.id);
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    await row.destroy();
    return res.json({ code: 0, message: 'ok', data: true });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

module.exports = { list, getOne, create, update, remove };
