require('dotenv').config();
const express = require('express');
const path = require('path');
const api = require('./src/routes');
const app = express();
const port = Number(process.env.PORT || 3000);
app.use(express.json({ limit: '1mb' }));
app.use(express.urlencoded({ extended: true }));
app.use(express.static(path.join(__dirname, 'public')));
// 统一成功响应结构，便于前端、Postman 与报告中的接口示例保持一致。
app.use((req, res, next) => {
  const send = res.json.bind(res);
  res.json = (body) => {
    if (body && typeof body === 'object' && Object.prototype.hasOwnProperty.call(body, 'success')) return send(body);
    return send({ success: true, data: body, error: null, message: '操作成功' });
  };
  next();
});
app.use('/api', api);
app.use('/api', (req, res) => res.status(404).json({ success: false, data: null, error: 'NOT_FOUND', message: '接口不存在' }));
app.use((error, req, res, next) => { console.error(error); res.status(error.status || 500).json({ success: false, data: null, error: error.code || 'INTERNAL_ERROR', message: error.message || '服务器内部错误' }); });
app.get('*', (req, res) => res.sendFile(path.join(__dirname, 'public', 'index.html')));
app.listen(port, '127.0.0.1', () => console.log(`农安智库运行于 http://localhost:${port}`));
