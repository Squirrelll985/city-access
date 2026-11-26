export const CATEGORIES = ["蔬菜", "水果", "粮油", "畜禽", "水产"];

export const MARKETS = [
  { name: "新发地批发市场", province: "北京" },
  { name: "大洋路批发市场", province: "北京" },
  { name: "江桥批发市场", province: "上海" },
  { name: "沪淮批发市场", province: "上海" },
  { name: "江南果菜批发市场", province: "广东" },
  { name: "布吉农产品批发市场", province: "广东" },
  { name: "匡山农产品批发市场", province: "山东" },
  { name: "城阳蔬菜批发市场", province: "山东" },
  { name: "寿光农产品物流园", province: "山东" },
  { name: "万邦农产品批发市场", province: "河南" },
  { name: "宏进农副产品批发市场", province: "河南" },
  { name: "桥西蔬菜批发市场", province: "河北" },
  { name: "众彩农副产品批发市场", province: "江苏" },
  { name: "良渚蔬菜批发市场", province: "浙江" },
  { name: "白沙洲农副产品大市场", province: "湖北" },
  { name: "红星农副产品大市场", province: "湖南" },
  { name: "濛阳农副产品批发市场", province: "四川" },
  { name: "欣桥农产品物流中心", province: "陕西" },
  { name: "盛发蔬菜批发市场", province: "辽宁" },
  { name: "王旗营蔬菜批发市场", province: "云南" },
];

export const CATEGORY_PRODUCTS = {
  蔬菜: ["大白菜", "土豆", "西红柿"],
  水果: ["苹果", "香蕉", "柑橘"],
  粮油: ["大米", "面粉", "大豆油"],
  畜禽: ["猪肉", "鸡蛋", "白条鸡"],
  水产: ["草鱼", "鲤鱼"],
};

export function productsOf(category) {
  return CATEGORY_PRODUCTS[category] || ["大白菜", "苹果", "猪肉"];
}

export function provinceOf(market, category) {
  if (market) {
    const found = MARKETS.find((item) => item.name === market);
    if (found) return found.province;
  }
  const provinceByCategory = {
    蔬菜: "北京",
    水果: "广东",
    粮油: "河南",
    畜禽: "山东",
    水产: "湖北",
  };
  return provinceByCategory[category] || "北京";
}
