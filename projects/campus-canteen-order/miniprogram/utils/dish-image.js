const DISH_IMAGE_MAP = {
  米饭: '/assets/dishes/mifan.jpg',
  馒头: '/assets/dishes/mantou.jpg',
  红烧肉: '/assets/dishes/hongshaorou.jpg',
  宫保鸡丁: '/assets/dishes/gongbaojiding.jpg',
  番茄炒蛋: '/assets/dishes/fanqiechaodan.jpg',
  清炒西兰花: '/assets/dishes/qingchaoxilanhua.jpg',
  紫菜蛋花汤: '/assets/dishes/zicaidanhuatang.jpg'
}

const DEFAULT_DISH_IMAGE = '/assets/dishes/default.jpg'

function getDishImage(dish) {
  if (dish && dish.imageUrl) return dish.imageUrl
  if (dish && dish.name && DISH_IMAGE_MAP[dish.name]) return DISH_IMAGE_MAP[dish.name]
  return DEFAULT_DISH_IMAGE
}

module.exports = {
  getDishImage,
  DEFAULT_DISH_IMAGE,
  DISH_IMAGE_MAP
}
