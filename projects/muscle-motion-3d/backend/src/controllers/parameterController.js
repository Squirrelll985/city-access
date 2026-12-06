const { MuscleParameter } = require('../models');

async function update(req, res) {
  try {
    const row = await MuscleParameter.findByPk(req.params.id);
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    const { muscle_name, contraction_ratio, tension, activation_level } = req.body;
    if (muscle_name !== undefined) row.muscle_name = muscle_name;
    if (contraction_ratio !== undefined) row.contraction_ratio = contraction_ratio;
    if (tension !== undefined) row.tension = tension;
    if (activation_level !== undefined) row.activation_level = activation_level;
    await row.save();
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function remove(req, res) {
  try {
    const row = await MuscleParameter.findByPk(req.params.id);
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    await row.destroy();
    return res.json({ code: 0, message: 'ok', data: true });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

module.exports = { update, remove };
