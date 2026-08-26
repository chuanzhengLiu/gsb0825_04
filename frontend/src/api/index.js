import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data && typeof data === 'object' && 'code' in data) {
      if (data.code === 200) return data.data
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return data
  },
  (error) => {
    const msg = error.response?.data?.message || error.message || '网络错误'
    return Promise.reject(new Error(msg))
  }
)

export const api = {
  dashboard: {
    stats: () => http.get('/dashboard/stats')
  },
  rooms: {
    list: () => http.get('/rooms'),
    get: (id) => http.get(`/rooms/${id}`),
    create: (data) => http.post('/rooms', data),
    update: (id, data) => http.put(`/rooms/${id}`, data),
    remove: (id) => http.delete(`/rooms/${id}`),
    types: () => http.get('/rooms/types'),
    createType: (data) => http.post('/rooms/types', data)
  },
  bookings: {
    list: (params) => http.get('/bookings', { params }),
    get: (id) => http.get(`/bookings/${id}`),
    create: (data) => http.post('/bookings', data),
    update: (id, data) => http.put(`/bookings/${id}`, data),
    remove: (id) => http.delete(`/bookings/${id}`),
    updateStatus: (id, status) => http.patch(`/bookings/${id}/status`, null, { params: { status } }),
    checkConflict: (params) => http.get('/bookings/conflict-check', { params }),
    calendar: (params) => http.get('/bookings/calendar', { params })
  },
  cleaning: {
    list: (params) => http.get('/cleaning/tasks', { params }),
    get: (id) => http.get(`/cleaning/tasks/${id}`),
    create: (data) => http.post('/cleaning/tasks', data),
    update: (id, data) => http.put(`/cleaning/tasks/${id}`, data),
    remove: (id) => http.delete(`/cleaning/tasks/${id}`),
    assign: (id, cleanerId) => http.patch(`/cleaning/tasks/${id}/assign`, { cleanerId }),
    autoAssign: (id) => http.post(`/cleaning/tasks/${id}/auto-assign`),
    updateStatus: (id, status) => http.patch(`/cleaning/tasks/${id}/status`, null, { params: { status } }),
    reschedule: (id, date) => http.patch(`/cleaning/tasks/${id}/reschedule`, null, { params: { date } })
  },
  cleaners: {
    list: () => http.get('/cleaners'),
    create: (data) => http.post('/cleaners', data),
    update: (id, data) => http.put(`/cleaners/${id}`, data),
    remove: (id) => http.delete(`/cleaners/${id}`)
  },
  checklists: {
    getByTask: (taskId) => http.get(`/checklists/task/${taskId}`),
    toggleItem: (itemId, checked) => http.patch(`/checklists/items/${itemId}`, { checked })
  },
  exceptions: {
    list: (params) => http.get('/exceptions', { params }),
    get: (id) => http.get(`/exceptions/${id}`),
    create: (data) => http.post('/exceptions', data),
    updateStatus: (id, status, resolution) => http.patch(`/exceptions/${id}/status`, { status, resolution }),
    remove: (id) => http.delete(`/exceptions/${id}`)
  },
  guests: {
    list: (params) => http.get('/guests', { params }),
    get: (id) => http.get(`/guests/${id}`),
    create: (data) => http.post('/guests', data),
    update: (id, data) => http.put(`/guests/${id}`, data),
    syncPolice: (id) => http.post(`/guests/${id}/sync-police`),
    remove: (id) => http.delete(`/guests/${id}`)
  },
  maintenance: {
    list: (params) => http.get('/maintenance', { params }),
    create: (data) => http.post('/maintenance', data),
    remove: (id) => http.delete(`/maintenance/${id}`)
  },
  revenue: {
    stats: (params) => http.get('/stats/revenue', { params })
  },
  checklistTemplates: {
    list: () => http.get('/checklist-templates'),
    create: (data) => http.post('/checklist-templates', data),
    update: (id, data) => http.put(`/checklist-templates/${id}`, data),
    remove: (id) => http.delete(`/checklist-templates/${id}`),
    items: (id) => http.get(`/checklist-templates/${id}/items`),
    addItem: (id, data) => http.post(`/checklist-templates/${id}/items`, data),
    updateItem: (itemId, data) => http.put(`/checklist-templates/items/${itemId}`, data),
    removeItem: (itemId) => http.delete(`/checklist-templates/items/${itemId}`)
  },
  upload: {
    photo: (file) => {
      const form = new FormData()
      form.append('file', file)
      return http.post('/upload/photo', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 30000
      })
    }
  },
  workOrders: {
    list: (params) => http.get('/work-orders', { params }),
    get: (id) => http.get(`/work-orders/${id}`),
    byException: (exceptionId) => http.get(`/work-orders/by-exception/${exceptionId}`),
    create: (data) => http.post('/work-orders', data),
    update: (id, data) => http.put(`/work-orders/${id}`, data),
    assign: (id, assignee, contact) => http.patch(`/work-orders/${id}/assign`, { assignee, contact }),
    updateStatus: (id, status, resolution) =>
      http.patch(`/work-orders/${id}/status`, null, { params: { status, resolution } }),
    remove: (id) => http.delete(`/work-orders/${id}`)
  }
}

export const STATUS_LABELS = {
  AVAILABLE: '空闲',
  BOOKED: '已订',
  OCCUPIED: '入住中',
  PENDING_CLEANING: '待清洁',
  MAINTENANCE: '维护中'
}

export const STATUS_COLORS = {
  AVAILABLE: 'available',
  BOOKED: 'booked',
  OCCUPIED: 'occupied',
  PENDING_CLEANING: 'pending',
  MAINTENANCE: 'maintenance'
}

export const BOOKING_STATUS_LABELS = {
  CONFIRMED: '已确认',
  CHECKED_IN: '已入住',
  CHECKED_OUT: '已退房',
  CANCELLED: '已取消'
}

export const CHANNEL_LABELS = {
  MEITUAN: '美团',
  CTRIP: '携程',
  TUJIA: '途家',
  OFFLINE: '线下',
  OTHER: '其他'
}

export const CHANNEL_COLORS = {
  MEITUAN: '#FFC107',
  CTRIP: '#2196F3',
  TUJIA: '#FF5722',
  OFFLINE: '#9E9E9E',
  OTHER: '#607D8B'
}

export const TASK_STATUS_LABELS = {
  PENDING: '待分配',
  ASSIGNED: '已分配',
  IN_PROGRESS: '进行中',
  COMPLETED: '已完成'
}

export const TASK_STATUS_COLORS = {
  PENDING: 'error',
  ASSIGNED: 'warning',
  IN_PROGRESS: 'info',
  COMPLETED: 'success'
}

export const MAINTENANCE_TYPE_LABELS = {
  PLUMBING: '水管卫浴',
  ELECTRICAL: '电路电器',
  FURNITURE: '家具损坏',
  APPLIANCE: '家电故障',
  CLEANLINESS: '清洁问题',
  OTHER: '其他'
}

export const WORK_ORDER_STATUS_LABELS = {
  PENDING: '待接单',
  ASSIGNED: '已派单',
  IN_PROGRESS: '维修中',
  COMPLETED: '已完成',
  CANCELLED: '已取消'
}

export const WORK_ORDER_STATUS_COLORS = {
  PENDING: 'error',
  ASSIGNED: 'warning',
  IN_PROGRESS: 'info',
  COMPLETED: 'success',
  CANCELLED: 'grey'
}

export const WORK_ORDER_PRIORITY_LABELS = {
  LOW: '低',
  MEDIUM: '中',
  HIGH: '高',
  URGENT: '紧急'
}

export const WORK_ORDER_PRIORITY_COLORS = {
  LOW: 'grey',
  MEDIUM: 'info',
  HIGH: 'warning',
  URGENT: 'error'
}

export default http
