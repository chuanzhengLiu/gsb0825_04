// 房态 -> 展示文案与颜色
export const ROOM_STATUS = {
  FREE: { label: '空闲', color: '#E0E0E0', text: '#424242' },
  BOOKED: { label: '已订', color: '#64B5F6', text: '#FFFFFF' },
  CHECKED_IN: { label: '入住中', color: '#43A047', text: '#FFFFFF' },
  TO_CLEAN: { label: '待清洁', color: '#FFB300', text: '#FFFFFF' },
  MAINTENANCE: { label: '维护中', color: '#E53935', text: '#FFFFFF' }
}

export const CHANNELS = [
  { value: 'MEITUAN', label: '美团' },
  { value: 'CTRIP', label: '携程' },
  { value: 'TUJIA', label: '途家' },
  { value: 'OFFLINE', label: '线下' }
]

export const BOOKING_STATUS = {
  BOOKED: '已预订',
  CHECKED_IN: '入住中',
  CHECKED_OUT: '已退房',
  CANCELLED: '已取消'
}

export const CLEANING_STATUS = {
  PENDING: { label: '待清洁', color: 'warning' },
  IN_PROGRESS: { label: '清洁中', color: 'info' },
  DONE: { label: '已完成', color: 'success' }
}

export const ISSUE_STATUS = {
  OPEN: { label: '待处理', color: 'error' },
  NOTIFIED: { label: '已通知维修', color: 'warning' },
  RESOLVED: { label: '已解决', color: 'success' }
}

export function fmtDate(d) {
  if (!d) return ''
  return typeof d === 'string' ? d.substring(0, 10) : d.toISOString().substring(0, 10)
}
