import request from './request'

/**
 * 文章公开接口
 * GET  /articles
 * GET  /articles/{id}
 * GET  /articles/hot
 * GET  /articles/archives
 * POST /articles/{id}/like
 */

export function getArticles(params = {}, config = {}) {
  return request.get('/articles', { params, ...config })
}

export function getArticleDetail(id, config = {}) {
  return request.get(`/articles/${id}`, config)
}

export function getHotArticles(limit = 5) {
  return request.get('/articles/hot', { params: { limit } })
}

export function getArticleArchives() {
  return request.get('/articles/archives')
}

export function likeArticle(id) {
  return request.post(`/articles/${id}/like`)
}
