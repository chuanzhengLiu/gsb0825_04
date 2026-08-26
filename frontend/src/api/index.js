import axios from 'axios'

// 统一 API 客户端。baseURL 走同源 /api，由 Vite 代理或 Nginx 转发到后端。
const api = axios.create({
  baseURL: '/api',
  timeout: 15000
})

export default api
