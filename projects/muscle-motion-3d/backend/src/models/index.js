const sequelize = require('../config/database');
const User = require('./User');
const MuscleModel = require('./MuscleModel');
const MotionSequence = require('./MotionSequence');
const MuscleParameter = require('./MuscleParameter');
const SceneConfig = require('./SceneConfig');
const OperationLog = require('./OperationLog');

MotionSequence.hasMany(MuscleParameter, { foreignKey: 'motion_id', as: 'parameters' });
MuscleParameter.belongsTo(MotionSequence, { foreignKey: 'motion_id', as: 'motion' });

User.hasMany(SceneConfig, { foreignKey: 'user_id', as: 'scene_configs' });
SceneConfig.belongsTo(User, { foreignKey: 'user_id', as: 'user' });

User.hasMany(OperationLog, { foreignKey: 'user_id', as: 'operation_logs' });
OperationLog.belongsTo(User, { foreignKey: 'user_id', as: 'user' });

module.exports = {
  sequelize,
  User,
  MuscleModel,
  MotionSequence,
  MuscleParameter,
  SceneConfig,
  OperationLog
};
