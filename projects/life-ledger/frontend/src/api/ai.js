import request from './request'

export const parseBill = data => request.post('/ai/parse', data)
export const getRecommendations = () => request.get('/ai/recommendations')
export const chat = data => request.post('/ai/chat', data)
