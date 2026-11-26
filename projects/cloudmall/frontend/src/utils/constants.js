export const ORDER_STATUS = {
  0: { text: '待支付', type: 'warning' },
  1: { text: '待发货', type: 'primary' },
  2: { text: '已发货', type: 'info' },
  3: { text: '已完成', type: 'success' },
  4: { text: '已取消', type: 'danger' }
}

export const ROLE_TEXT = { 0: '消费者', 1: '商家', 2: '管理员' }
export const ROLE_TYPE = { 0: 'info', 1: 'warning', 2: 'danger' }

export const money = (value) => Number(value || 0).toFixed(2)

export const dateText = (value) => (value ? String(value).replace('T', ' ').slice(0, 16) : '')
