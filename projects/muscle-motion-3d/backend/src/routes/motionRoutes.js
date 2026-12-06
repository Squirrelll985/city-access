const express = require('express');
const router = express.Router();
const ctrl = require('../controllers/motionController');
const { authRequired, adminOnly } = require('../middleware/auth');

router.get('/', ctrl.list);
router.get('/:motionId/parameters', ctrl.listParameters);
router.post('/:motionId/parameters', authRequired, adminOnly, ctrl.createParameters);
router.get('/:id', ctrl.getOne);
router.post('/', authRequired, adminOnly, ctrl.create);
router.put('/:id', authRequired, adminOnly, ctrl.update);
router.delete('/:id', authRequired, adminOnly, ctrl.remove);

module.exports = router;
