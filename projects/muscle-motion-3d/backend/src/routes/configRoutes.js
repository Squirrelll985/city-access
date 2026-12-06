const express = require('express');
const router = express.Router();
const ctrl = require('../controllers/configController');
const { authRequired } = require('../middleware/auth');

router.get('/', authRequired, ctrl.list);
router.get('/:id', authRequired, ctrl.getOne);
router.post('/', authRequired, ctrl.create);
router.put('/:id', authRequired, ctrl.update);
router.delete('/:id', authRequired, ctrl.remove);

module.exports = router;
