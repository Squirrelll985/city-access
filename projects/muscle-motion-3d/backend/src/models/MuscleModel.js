const { DataTypes } = require('sequelize');
const sequelize = require('../config/database');

const MuscleModel = sequelize.define(
  'MuscleModel',
  {
    id: {
      type: DataTypes.INTEGER.UNSIGNED,
      autoIncrement: true,
      primaryKey: true
    },
    name: { type: DataTypes.STRING(128), allowNull: false },
    model_path: { type: DataTypes.STRING(512), allowNull: false },
    type: { type: DataTypes.STRING(32), allowNull: false, defaultValue: 'full_body' },
    description: { type: DataTypes.TEXT, allowNull: true },
    created_at: { type: DataTypes.DATE, allowNull: false, defaultValue: DataTypes.NOW }
  },
  {
    tableName: 'muscle_models',
    timestamps: false
  }
);

module.exports = MuscleModel;
