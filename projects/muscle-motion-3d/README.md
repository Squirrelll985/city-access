# 人体肌肉运动三维可视化模拟系统

## 系统截图

**三维运动仿真**

![三维运动仿真](docs/screenshots/simulation.jpg)

**教学模型库**

![教学模型库](docs/screenshots/models.jpg)

**系统登录页**

![系统登录页](docs/screenshots/login.jpg)

## 本地运行

执行 `database/schema.sql` 初始化 MySQL。将 `backend/.env.example` 复制为 `backend/.env` 并配置数据库及 JWT 密钥。在 `backend` 执行 `npm ci`、`npm run seed` 和 `npm start`。前端使用 `npm ci` 和 `npm run dev`。外部人体模型请按 public 内说明自行准备，本地可先使用程序生成的演示模型。
