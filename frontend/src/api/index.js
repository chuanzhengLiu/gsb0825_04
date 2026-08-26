import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

api.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const { status, data } = error.response || {}
    // 400 / 409 属于业务错误（如订单冲突、清单未勾完），把响应体抛给页面做提示
    if (status === 400 || status === 409) {
      throw data && typeof data === 'object' ? data : { message: String(data || '请求失败') }
    }
    throw {
      message: (data && data.message) || error.message || '网络错误，请稍后重试',
    }
  },
)

export default api
