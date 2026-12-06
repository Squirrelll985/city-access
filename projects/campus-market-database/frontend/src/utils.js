export function categoryLabel(c) {
  const map = {
    DailyGoods: '生活用品',
    Book: '图书',
    Electronics: '电子',
    Furniture: '家具',
  }
  return map[c] || c
}

export function statusLabel(s) {
  return s === 1 ? '已售出' : '未售出'
}
