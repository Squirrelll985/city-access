/** 商品展示图：优先使用管理员上传的本地图，否则占位图 */
export function itemImageSrc(item, w = 400, h = 260) {
  if (item?.imageUrl) {
    const url = item.imageUrl.trim()
    if (url.startsWith('http://') || url.startsWith('https://')) {
      return url
    }
    return url.startsWith('/') ? url : `/${url}`
  }
  if (!item?.itemId) {
    return ''
  }
  return `https://picsum.photos/seed/${encodeURIComponent(item.itemId)}/${w}/${h}`
}

/** 本地图加载失败时回退到占位图 */
export function onItemImageError(event, item, w = 400, h = 260) {
  const el = event?.target
  if (!el || !item?.itemId) return
  const fallback = `https://picsum.photos/seed/${encodeURIComponent(item.itemId)}/${w}/${h}`
  if (el.src !== fallback) {
    el.src = fallback
  }
}
