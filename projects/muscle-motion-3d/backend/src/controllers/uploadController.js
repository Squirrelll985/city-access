function handleUpload(req, res) {
  if (!req.file) {
    return res.status(400).json({ code: 400, message: '未选择文件', data: null });
  }
  const publicPath = `/uploads/${req.file.filename}`;
  return res.json({
    code: 0,
    message: 'ok',
    data: {
      filename: req.file.filename,
      originalname: req.file.originalname,
      size: req.file.size,
      url: publicPath
    }
  });
}

module.exports = { handleUpload };
