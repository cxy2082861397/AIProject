import axios from 'axios'

export const apiBase = (import.meta.env.VITE_API_BASE || '/api').replace(/\/$/, '')
export const api = axios.create({ baseURL: apiBase, timeout: 120000 })

export function errorMessage(error) {
  return error.response?.data?.detail || error.response?.data?.message || error.message || '请求失败，请稍后重试'
}
