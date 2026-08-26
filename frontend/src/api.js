import axios from 'axios'

const api = axios.create({
  baseURL: '/',
  timeout: 20000
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('innflow_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (resp) => resp.data,
  (error) => {
    const status = error.response?.status
    const data = error.response?.data || {}
    const message = data.message || error.message || '网络错误'
    if (status === 401) {
      localStorage.removeItem('innflow_token')
      localStorage.removeItem('innflow_user')
      if (!location.pathname.endsWith('/login')) {
        location.href = '/login'
      }
    }
    return Promise.reject({ status, message, conflicts: data.conflicts || [] })
  }
)

export default api
