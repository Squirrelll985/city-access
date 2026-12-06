import request from './request'

export const getSummary = () => request.get('/statistics/summary')
export const getTrend = () => request.get('/statistics/trend')
export const getCategoryStats = () => request.get('/statistics/category')
export const getAlerts = () => request.get('/alerts')
