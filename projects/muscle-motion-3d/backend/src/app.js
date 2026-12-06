require('dotenv').config();
const path = require('path');
const express = require('express');
const cors = require('cors');
const { uploadDir } = require('./middleware/upload');

const app = express();

app.use(
  cors({
    origin: true,
    credentials: true
  })
);
app.use(express.json({ limit: '10mb' }));
app.use(express.urlencoded({ extended: true }));

app.use('/uploads', express.static(uploadDir));

app.get('/api/health', (_req, res) => {
  res.json({ code: 0, message: 'ok', data: { service: 'muscle-viz-backend' } });
});

app.use('/api/auth', require('./routes/authRoutes'));
app.use('/api/models', require('./routes/modelRoutes'));
app.use('/api/motions', require('./routes/motionRoutes'));
app.use('/api/parameters', require('./routes/parameterRoutes'));
app.use('/api/configs', require('./routes/configRoutes'));
app.use('/api/logs', require('./routes/logRoutes'));
app.use('/api/upload', require('./routes/uploadRoutes'));

app.use((err, _req, res, _next) => {
  console.error(err);
  const status = err.status || 500;
  res.status(status).json({
    code: status,
    message: err.message || '服务器错误',
    data: null
  });
});

module.exports = app;
