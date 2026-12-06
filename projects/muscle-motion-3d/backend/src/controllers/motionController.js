const { MotionSequence, MuscleParameter } = require('../models');
const { Op } = require('sequelize');

async function list(req, res) {
  try {
    const { action_type } = req.query;
    const where = {};
    if (action_type) where.action_type = action_type;
    const rows = await MotionSequence.findAll({
      where,
      order: [['id', 'ASC']]
    });
    return res.json({ code: 0, message: 'ok', data: rows });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function getOne(req, res) {
  try {
    const row = await MotionSequence.findByPk(req.params.id, {
      include: [{ model: MuscleParameter, as: 'parameters' }]
    });
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function create(req, res) {
  try {
    const { name, action_type, json_data, duration } = req.body;
    if (!name || !action_type || json_data === undefined) {
      return res
        .status(400)
        .json({ code: 400, message: 'name、action_type、json_data 必填', data: null });
    }
    const row = await MotionSequence.create({
      name,
      action_type,
      json_data,
      duration: duration ?? 0
    });
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function update(req, res) {
  try {
    const row = await MotionSequence.findByPk(req.params.id);
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    const { name, action_type, json_data, duration } = req.body;
    if (name !== undefined) row.name = name;
    if (action_type !== undefined) row.action_type = action_type;
    if (json_data !== undefined) row.json_data = json_data;
    if (duration !== undefined) row.duration = duration;
    await row.save();
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function remove(req, res) {
  try {
    const row = await MotionSequence.findByPk(req.params.id);
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    await row.destroy();
    return res.json({ code: 0, message: 'ok', data: true });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function listParameters(req, res) {
  try {
    const motionId = req.params.motionId;
    const rows = await MuscleParameter.findAll({
      where: { motion_id: motionId },
      order: [['id', 'ASC']]
    });
    return res.json({ code: 0, message: 'ok', data: rows });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function createParameters(req, res) {
  try {
    const motionId = req.params.motionId;
    const motion = await MotionSequence.findByPk(motionId);
    if (!motion) return res.status(404).json({ code: 404, message: '动作不存在', data: null });
    const items = Array.isArray(req.body) ? req.body : req.body.items;
    if (!items || !Array.isArray(items)) {
      return res.status(400).json({ code: 400, message: '请提交数组 items', data: null });
    }
    const created = await MuscleParameter.bulkCreate(
      items.map((it) => ({
        motion_id: motionId,
        muscle_name: it.muscle_name,
        contraction_ratio: it.contraction_ratio,
        tension: it.tension,
        activation_level: it.activation_level
      }))
    );
    return res.json({ code: 0, message: 'ok', data: created });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

module.exports = {
  list,
  getOne,
  create,
  update,
  remove,
  listParameters,
  createParameters
};
