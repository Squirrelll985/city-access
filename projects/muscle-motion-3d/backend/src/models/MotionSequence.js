const { DataTypes } = require('sequelize');
const sequelize = require('../config/database');

const MotionSequence = sequelize.define(
  'MotionSequence',
  {
    id: {
      type: DataTypes.INTEGER.UNSIGNED,
      autoIncrement: true,
      primaryKey: true
    },
    name: { type: DataTypes.STRING(128), allowNull: false },
    action_type: { type: DataTypes.STRING(64), allowNull: false },
    json_data: { type: DataTypes.JSON, allowNull: false },
    duration: { type: DataTypes.DECIMAL(10, 3), allowNull: false, defaultValue: 0 },
    created_at: { type: DataTypes.DATE, allowNull: false, defaultValue: DataTypes.NOW }
  },
  {
    tableName: 'motion_sequences',
    timestamps: false
  }
);

module.exports = MotionSequence;
