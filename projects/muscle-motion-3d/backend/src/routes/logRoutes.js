const express = require('express');
const router = express.Router();
const ctrl = require('../controllers/logController');
const { authRequired } = require('../middleware/auth');

router.get('/', authRequired, ctrl.list);
router.post('/', authRequired, ctrl.create);

module.exports = router;
