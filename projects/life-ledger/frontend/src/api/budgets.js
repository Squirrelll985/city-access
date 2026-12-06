import request from './request'

export const listBudgets = params => request.get('/budgets', { params })
export const createBudget = data => request.post('/budgets', data)
