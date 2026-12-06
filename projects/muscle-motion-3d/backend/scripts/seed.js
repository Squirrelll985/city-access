/**
 * 初始化管理员、演示模型与预设动作（需先执行 database/schema.sql 并配置 .env）
 * 用法: npm run seed
 */
require('dotenv').config({ path: require('path').join(__dirname, '../.env') });
const bcrypt = require('bcryptjs');
const { sequelize, User, MuscleModel, MotionSequence, MuscleParameter } = require('../src/models');

function motionJson(name, duration, jointsFrom, jointsTo) {
  return {
    version: 1,
    label: name,
    duration,
    keyframes: [
      { t: 0, joints: jointsFrom },
      { t: duration, joints: jointsTo }
    ]
  };
}

async function run() {
  await sequelize.authenticate();

  await User.findOrCreate({
    where: { username: 'admin' },
    defaults: {
      password: await bcrypt.hash('admin123', 10),
      role: 'admin'
    }
  });

  await MuscleModel.findOrCreate({
    where: { name: '演示骨骼-程序骨架' },
    defaults: {
      model_path: '/models/demo-rig.json',
      type: 'full_body',
      description: '前端内置程序骨架；可上传 GLB 替换'
    }
  });

  const presets = [
    {
      name: '屈肘（左）',
      action_type: 'flex_elbow',
      duration: 3,
      json_data: motionJson('屈肘', 3, { elbow_L: 10, shoulder_L: 15 }, { elbow_L: 140, shoulder_L: 20 })
    },
    {
      name: '伸肘（左）',
      action_type: 'extend_elbow',
      duration: 3,
      json_data: motionJson('伸肘', 3, { elbow_L: 140, shoulder_L: 20 }, { elbow_L: 10, shoulder_L: 15 })
    },
    {
      name: '肩外展（左）',
      action_type: 'shoulder_abduction',
      duration: 4,
      json_data: motionJson('肩外展', 4, { elbow_L: 30, shoulder_L: 0 }, { elbow_L: 30, shoulder_L: 85 })
    },
    {
      name: '下蹲',
      action_type: 'squat',
      duration: 4,
      json_data: motionJson(
        '下蹲',
        4,
        { hip_L: 0, knee_L: 0, hip_R: 0, knee_R: 0 },
        { hip_L: 75, knee_L: 95, hip_R: 75, knee_R: 95 }
      )
    },
    {
      name: '步行周期（简化）',
      action_type: 'gait',
      duration: 4,
      json_data: {
        version: 1,
        label: '步行',
        duration: 4,
        loop: true,
        /* hip>0：该侧腿摆向身前；hip<0：髋伸、腿在身后支撑。0s/2s 为左右顶峰（一前一后交叉），1s/3s 为换脚过渡 */
        keyframes: [
          {
            t: 0,
            joints: { hip_L: 34, knee_L: 48, hip_R: -22, knee_R: 6 }
          },
          {
            t: 1,
            joints: { hip_L: -6, knee_L: 16, hip_R: 20, knee_R: 44 }
          },
          {
            t: 2,
            joints: { hip_L: -22, knee_L: 6, hip_R: 34, knee_R: 48 }
          },
          {
            t: 3,
            joints: { hip_L: 20, knee_L: 44, hip_R: -6, knee_R: 16 }
          },
          {
            t: 4,
            joints: { hip_L: 34, knee_L: 48, hip_R: -22, knee_R: 6 }
          }
        ]
      }
    }
  ];

  for (const p of presets) {
    const [row, created] = await MotionSequence.findOrCreate({
      where: { action_type: p.action_type },
      defaults: {
        name: p.name,
        json_data: p.json_data,
        duration: p.duration
      }
    });
    if (!created) {
      row.name = p.name;
      row.json_data = p.json_data;
      row.duration = p.duration;
      await row.save();
    }

    const mid = row.id;
    await MuscleParameter.destroy({ where: { motion_id: mid } });
    const muscles =
      p.action_type === 'gait'
        ? [
            { muscle_name: '股直肌', contraction_ratio: 0.45, tension: 120, activation_level: 0.62 },
            { muscle_name: '腓肠肌', contraction_ratio: 0.38, tension: 95, activation_level: 0.55 }
          ]
        : [
            { muscle_name: '肱二头肌', contraction_ratio: 0.72, tension: 210, activation_level: 0.78 },
            { muscle_name: '肱肌', contraction_ratio: 0.55, tension: 165, activation_level: 0.6 }
          ];
    await MuscleParameter.bulkCreate(
      muscles.map((m) => ({
        motion_id: mid,
        muscle_name: m.muscle_name,
        contraction_ratio: m.contraction_ratio,
        tension: m.tension,
        activation_level: m.activation_level
      }))
    );
  }

  console.log('Seed 完成。默认账号 admin / admin123');
  process.exit(0);
}

run().catch((e) => {
  console.error(e);
  process.exit(1);
});
