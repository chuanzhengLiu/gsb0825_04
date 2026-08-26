export const CHANNELS = [
  { value: 'MEITUAN', label: '美团', color: '#FFD100' },
  { value: 'CTRIP', label: '携程', color: '#2577E3' },
  { value: 'TUJIA', label: '途家', color: '#E8541C' },
  { value: 'OFFLINE', label: '线下', color: '#7E57C2' },
  { value: 'DIRECT', label: '直客', color: '#607D8B' }
]

export const CHANNEL_MAP = Object.fromEntries(CHANNELS.map((c) => [c.value, c]))

export const ORDER_STATUSES = [
  { value: 'CONFIRMED', label: '已确认', color: 'info' },
  { value: 'CHECKED_IN', label: '入住中', color: 'success' },
  { value: 'CHECKED_OUT', label: '已退房', color: 'grey' },
  { value: 'CANCELLED', label: '已取消', color: 'error' }
]

export const ORDER_STATUS_MAP = Object.fromEntries(ORDER_STATUSES.map((s) => [s.value, s]))

export const TASK_STATUSES = [
  { value: 'PENDING', label: '待分配', color: 'error' },
  { value: 'ASSIGNED', label: '待清洁', color: 'warning' },
  { value: 'IN_PROGRESS', label: '清洁中', color: 'info' },
  { value: 'DONE', label: '已完成', color: 'success' },
  { value: 'INSPECTED', label: '已检查', color: 'primary' },
  { value: 'CANCELLED', label: '已取消', color: 'grey' }
]

export const TASK_STATUS_MAP = Object.fromEntries(TASK_STATUSES.map((s) => [s.value, s]))

export const EXCEPTION_STATUSES = [
  { value: 'OPEN', label: '待处理', color: 'error' },
  { value: 'REPAIRING', label: '维修中', color: 'warning' },
  { value: 'RESOLVED', label: '已解决', color: 'success' }
]

export const EXCEPTION_STATUS_MAP = Object.fromEntries(EXCEPTION_STATUSES.map((s) => [s.value, s]))

// 房态五种状态对应的样式
export const ROOM_STATUS_STYLE = {
  AVAILABLE: { label: '空闲', bg: '#F1F8E9', color: '#7CB342', text: '#33691E' },
  BOOKED: { label: '已订', bg: '#E3F2FD', color: '#42A5F5', text: '#0D47A1' },
  OCCUPIED: { label: '入住中', bg: '#E8F5E9', color: '#2E7D5B', text: '#1B5E20' },
  TO_CLEAN: { label: '待清洁', bg: '#FFF3E0', color: '#FB8C00', text: '#E65100' },
  MAINTENANCE: { label: '维护中', bg: '#ECEFF1', color: '#78909C', text: '#37474F' }
}

export function fmtDate(d) {
  if (!d) return ''
  return String(d).substring(0, 10)
}

export function todayStr() {
  return new Date().toISOString().substring(0, 10)
}

export function addDays(dateStr, days) {
  const d = new Date(dateStr + 'T00:00:00')
  d.setDate(d.getDate() + days)
  return d.toISOString().substring(0, 10)
}

export function weekday(dateStr) {
  const names = ['日', '一', '二', '三', '四', '五', '六']
  return names[new Date(dateStr + 'T00:00:00').getDay()]
}

export function fmtDateTime(v) {
  if (!v) return ''
  return String(v).replace('T', ' ').substring(0, 16)
}
