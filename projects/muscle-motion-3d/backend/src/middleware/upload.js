const path = require('path');
const fs = require('fs');
const multer = require('multer');

const uploadDir = path.join(__dirname, '../../', process.env.UPLOAD_DIR || 'uploads');

if (!fs.existsSync(uploadDir)) {
  fs.mkdirSync(uploadDir, { recursive: true });
}

const storage = multer.diskStorage({
  destination: (_req, _file, cb) => cb(null, uploadDir),
  filename: (_req, file, cb) => {
    const ext = path.extname(file.originalname) || '';
    const base = path.basename(file.originalname, ext).replace(/[^\w\u4e00-\u9fa5-]/g, '_');
    cb(null, `${Date.now()}_${base}${ext}`);
  }
});

const allowed = /\.(glb|gltf|json|csv)$/i;

function fileFilter(_req, file, cb) {
  if (allowed.test(file.originalname)) {
    cb(null, true);
  } else {
    cb(new Error('仅允许上传 .glb .gltf .json .csv 文件'));
  }
}

const maxMb = Number(process.env.MAX_FILE_MB) || 50;

const upload = multer({
  storage,
  fileFilter,
  limits: { fileSize: maxMb * 1024 * 1024 }
});

module.exports = { upload, uploadDir };
