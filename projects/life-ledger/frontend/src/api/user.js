import request from './request'

export const login = data => request.post('/auth/login', data)
export const register = data => request.post('/auth/register', data)
export const getProfile = () => request.get('/users/me')
export const updateProfile = data => request.put('/users/me', data)
export const updatePassword = data => request.put('/users/password', data)
