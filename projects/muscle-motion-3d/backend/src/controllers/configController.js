const { SceneConfig } = require('../models');

async function list(req, res) {
  try {
    const rows = await SceneConfig.findAll({
      where: { user_id: req.user.id },
      order: [['updated_at', 'DESC']]
    });
    return res.json({ code: 0, message: 'ok', data: rows });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function getOne(req, res) {
  try {
    const row = await SceneConfig.findOne({
      where: { id: req.params.id, user_id: req.user.id }
    });
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function create(req, res) {
  try {
    const { config_name, camera_state, visible_layers, selected_muscles, params_json } = req.body;
    if (!config_name) {
      return res.status(400).json({ code: 400, message: 'config_name 必填', data: null });
    }
    const row = await SceneConfig.create({
      user_id: req.user.id,
      config_name,
      camera_state: camera_state ?? null,
      visible_layers: visible_layers ?? null,
      selected_muscles: selected_muscles ?? null,
      params_json: params_json ?? null
    });
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function update(req, res) {
  try {
    const row = await SceneConfig.findOne({
      where: { id: req.params.id, user_id: req.user.id }
    });
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    const { config_name, camera_state, visible_layers, selected_muscles, params_json } = req.body;
    if (config_name !== undefined) row.config_name = config_name;
    if (camera_state !== undefined) row.camera_state = camera_state;
    if (visible_layers !== undefined) row.visible_layers = visible_layers;
    if (selected_muscles !== undefined) row.selected_muscles = selected_muscles;
    if (params_json !== undefined) row.params_json = params_json;
    row.updated_at = new Date();
    await row.save();
    return res.json({ code: 0, message: 'ok', data: row });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

async function remove(req, res) {
  try {
    const row = await SceneConfig.findOne({
      where: { id: req.params.id, user_id: req.user.id }
    });
    if (!row) return res.status(404).json({ code: 404, message: '未找到', data: null });
    await row.destroy();
    return res.json({ code: 0, message: 'ok', data: true });
  } catch (e) {
    return res.status(500).json({ code: 500, message: e.message, data: null });
  }
}

module.exports = { list, getOne, create, update, remove };
