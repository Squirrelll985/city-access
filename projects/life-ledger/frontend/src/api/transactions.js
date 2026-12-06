import request from './request'

export const listTransactions = params => request.get('/transactions', { params })
export const createTransaction = data => request.post('/transactions', data)
export const updateTransaction = (id, data) => request.put(`/transactions/${id}`, data)
export const deleteTransaction = id => request.delete(`/transactions/${id}`)
