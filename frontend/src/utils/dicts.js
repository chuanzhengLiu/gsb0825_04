import dayjs from 'dayjs'

export const CHANNELS = [
  { value: 'MEITUAN', text: '美团' },
  { value: 'CTRIP', text: '携程' },
  { value: 'TUJIA', text: '途家' },
  { value: 'MANUAL', text: '手动录入' },
]

export const ORDER_STATUS = [
  { value: 'CONFIRMED', text: '已确认', color: 'blue' },
  { value: 'CHECKED_IN', text: '已入住', color: 'orange' },
  { value: 'CHECKED_OUT', text: '已退房', color: 'grey' },
  { value: 'CANCELLED', text: '已取消', color: 'red' },
]

export const DAY_STATUS = {
  VACANT: { text: '空闲', color: '#43a047' },
  BOOKED: { text: '已订', color: '#1e88e5' },
  OCCUPIED: { text: '入住中', color: '#fb8c00' },
  CLEANING: { text: '待清洁', color: '#8e24aa' },
  MAINTENANCE: { text: '维护中', color: '#757575' },
}

export const TASK_STATUS = [
  { value: 'PENDING', text: '待分配', color: 'grey' },
  { value: 'ASSIGNED', text: '已分配', color: 'blue' },
  { value: 'IN_PROGRESS', text: '清洁中', color: 'orange' },
  { value: 'DONE', text: '已完成', color: 'green' },
]

export const REPORT_STATUS = [
  { value: 'OPEN', text: '待处理', color: 'red' },
  { value: 'IN_PROGRESS', text: '处理中', color: 'orange' },
  { value: 'RESOLVED', text: '已解决', color: 'green' },
]

const find = (list, v) => list.find((i) => i.value === v)

export const channelText = (v) => find(CHANNELS, v)?.text || v || '-'
export const orderStatus = (v) => find(ORDER_STATUS, v) || { text: v || '-', color: 'grey' }
export const taskStatus = (v) => find(TASK_STATUS, v) || { text: v || '-', color: 'grey' }
export const reportStatus = (v) => find(REPORT_STATUS, v) || { text: v || '-', color: 'grey' }
export const dayStatus = (v) => DAY_STATUS[v] || { text: v || '-', color: '#9e9e9e' }

export const fmtDate = (v) => (v ? dayjs(v).format('YYYY-MM-DD') : '-')
export const fmtMoney = (v) => `¥${Number(v ?? 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`

// 后端入住率可能返回小数（0.85）或百分数（85），统一按百分比显示
export const fmtPct = (v) => {
  if (v === null || v === undefined || v === '') return '-'
  let n = Number(v)
  if (Number.isNaN(n)) return '-'
  if (n <= 1) n *= 100
  return `${n.toFixed(1)}%`
}

export const roomName = (room) => room?.name ?? room?.roomName ?? '-'
