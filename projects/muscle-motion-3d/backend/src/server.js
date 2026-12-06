require('dotenv').config();
const http = require('http');
const { Server } = require('socket.io');
const app = require('./app');
const { sequelize } = require('./models');

const PORT = Number(process.env.PORT) || 3000;

const server = http.createServer(app);

const io = new Server(server, {
  cors: { origin: true, credentials: true }
});

io.on('connection', (socket) => {
  socket.emit('welcome', { message: '实时通道已连接（预留：肌电/动捕推送）' });

  socket.on('sim:telemetry', (payload) => {
    io.emit('sim:telemetry', { ...payload, serverTs: Date.now() });
  });

  socket.on('disconnect', () => {});
});

async function start() {
  try {
    await sequelize.authenticate();
    console.log('MySQL 连接成功');
  } catch (e) {
    console.error('数据库连接失败:', e.message);
    process.exit(1);
  }

  server.listen(PORT, () => {
    console.log(`API & Socket.IO 运行于 http://localhost:${PORT}`);
  });
}

start();

module.exports = { server, io };
