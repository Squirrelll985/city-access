const { DataTypes } = require('sequelize');
const sequelize = require('../config/database');

const MuscleParameter = sequelize.define(
  'MuscleParameter',
  {
    id: {
      type: DataTypes.INTEGER.UNSIGNED,
      autoIncrement: true,
      primaryKey: true
    },
    motion_id: { type: DataTypes.INTEGER.UNSIGNED, allowNull: false },
    muscle_name: { type: DataTypes.STRING(128), allowNull: false },
    contraction_ratio: { type: DataTypes.DECIMAL(6, 4), allowNull: true },
    tension: { type: DataTypes.DECIMAL(12, 4), allowNull: true },
    activation_level: { type: DataTypes.DECIMAL(6, 4), allowNull: true }
  },
  {
    tableName: 'muscle_parameters',
    timestamps: false
  }
);

module.exports = MuscleParameter;
