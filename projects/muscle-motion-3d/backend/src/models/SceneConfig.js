const { DataTypes } = require('sequelize');
const sequelize = require('../config/database');

const SceneConfig = sequelize.define(
  'SceneConfig',
  {
    id: {
      type: DataTypes.INTEGER.UNSIGNED,
      autoIncrement: true,
      primaryKey: true
    },
    user_id: { type: DataTypes.INTEGER.UNSIGNED, allowNull: false },
    config_name: { type: DataTypes.STRING(128), allowNull: false },
    camera_state: { type: DataTypes.JSON, allowNull: true },
    visible_layers: { type: DataTypes.JSON, allowNull: true },
    selected_muscles: { type: DataTypes.JSON, allowNull: true },
    params_json: { type: DataTypes.JSON, allowNull: true },
    created_at: { type: DataTypes.DATE, allowNull: false, defaultValue: DataTypes.NOW },
    updated_at: { type: DataTypes.DATE, allowNull: false, defaultValue: DataTypes.NOW }
  },
  {
    tableName: 'scene_configs',
    timestamps: false
  }
);

module.exports = SceneConfig;
