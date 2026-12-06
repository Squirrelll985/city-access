const { DataTypes } = require('sequelize');
const sequelize = require('../config/database');

const OperationLog = sequelize.define(
  'OperationLog',
  {
    id: {
      type: DataTypes.BIGINT.UNSIGNED,
      autoIncrement: true,
      primaryKey: true
    },
    user_id: { type: DataTypes.INTEGER.UNSIGNED, allowNull: true },
    action_type: { type: DataTypes.STRING(64), allowNull: false },
    action_detail: { type: DataTypes.JSON, allowNull: true },
    created_at: { type: DataTypes.DATE, allowNull: false, defaultValue: DataTypes.NOW }
  },
  {
    tableName: 'operation_logs',
    timestamps: false
  }
);

module.exports = OperationLog;
