const express = require('express');
const router = express.Router();
const { upload } = require('../middleware/upload');
const { handleUpload } = require('../controllers/uploadController');
const { authRequired } = require('../middleware/auth');

router.post('/', authRequired, upload.single('file'), handleUpload);

module.exports = router;
