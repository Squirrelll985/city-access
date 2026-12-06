const express = require('express');
const router = express.Router();
const ctrl = require('../controllers/parameterController');
const { authRequired, adminOnly } = require('../middleware/auth');

router.put('/:id', authRequired, adminOnly, ctrl.update);
router.delete('/:id', authRequired, adminOnly, ctrl.remove);

module.exports = router;
