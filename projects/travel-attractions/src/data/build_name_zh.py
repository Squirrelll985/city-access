"""A small Chinese name dictionary for famous attractions and experiences.

Proper nouns are kept in their original language when no reliable Chinese name
is known; this file covers the most visible items in the demo cities.
"""
from __future__ import annotations

import sys
from pathlib import Path

import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import DATA_PROC  # noqa: E402

M = {
    # Amsterdam
    "Concertgebouw": "皇家音乐厅", "Royal Palace": "王宫", "Westerkerk": "西教堂",
    "Anne Frank House": "安妮之家", "Beurs van Berlage": "贝拉赫交易所",
    "Bijlmermonument": "拜尔默纪念碑", "Van Gogh Museum": "梵高博物馆",
    "Natura Artis Magistra Zoo": "阿蒂斯动物园", "Begijnhof": "贝居安会院",
    "Homomonument": "同性恋纪念碑", "Oude Kerk": "老教堂",
    "Civic Guards Gallery": "公民卫队画廊", "Rijksmuseum": "国立博物馆",
    "Rembrandt House": "伦勃朗故居", "Vondelpark": "冯德尔公园",
    "Scheepvaartmuseum": "海事博物馆", "Nieuwe Kerk": "新教堂",
    "Pathé Tuschinski": "图申斯基剧院", "Heineken Experience": "喜力体验馆",
    "Dam Square": "水坝广场", "Bloemenmarkt": "花卉市场",
    "Albert Cuyp Market": "阿尔伯特市场", "Foodhallen": "美食大厅",
    "Ten Katemarkt": "十猫市场", "Canal Cruise": "运河游船",
    "NEMO": "尼莫科学博物馆", "Torture Museum": "酷刑博物馆",
    "Hannekes Boom": "汉内克斯码头", "De Poezenboot": "猫船",
    "Oranje Voetbal Museum": "奥兰治足球博物馆",
    "Electrische Museumtramlijn Amsterdam": "阿姆斯特丹博物馆电车",
    "Amstelstation murals": "阿姆斯特尔车站壁画",
    "Friday Night Skate": "周五夜滑",
    "Amsterdam Pipe Museum": "阿姆斯特丹烟斗博物馆",
    "Madame Tussauds": "杜莎夫人蜡像馆",
    "Amsterdam Dungeon": "阿姆斯特丹地牢",
    # Bangkok
    "Lumphini Park": "伦披尼公园", "Victory Monument": "胜利纪念碑",
    "Wat Ratchabophit": "拉差波比寺", "National Museum": "国家博物馆",
    "Wat Rakhang": "拉康寺", "Wat Suwannaram": "素万那兰寺",
    "Saranrom Park": "萨兰隆公园", "Wat Suthat and the Giant Swing": "素塔寺与秋千",
    "Wat Pathum Wanaram": "巴吞哇那兰寺", "Wat Ratchapradit": "拉差帕迪寺",
    "Wat Ratchaburana": "拉差布拉那寺", "Wat Chana Songkhram": "差纳颂堪寺",
    "Grand Palace": "大皇宫", "Wat Pho": "卧佛寺", "Wat Arun": "郑王庙",
    # Barcelona
    "Park Güell": "桂尔公园", "La Pedrera": "米拉之家", "Sagrada Família": "圣家堂",
    "Casa Batlló": "巴特罗之家", "Torre Glòries": "荣耀塔",
    "Hipostila Room and Grand Plaza": "百柱厅", "Casa Vicens": "维森斯之家",
    "La Rambla": "兰布拉大道", "Parc de la Ciutadella": "城堡公园",
    "Palau de la Música Catalana": "加泰罗尼亚音乐宫",
    "Barcelona Pavilion": "巴塞罗那馆", "Picasso Museum": "毕加索博物馆",
    # London
    "St Paul's Cathedral": "圣保罗大教堂", "Kensington Palace": "肯辛顿宫",
    "Wallace Collection": "华莱士收藏馆", "Natural History Museum": "自然历史博物馆",
    "The Shard": "碎片大厦", "Abbey Road Studios": "艾比路录音室",
    "British Museum": "大英博物馆", "Tower of London": "伦敦塔",
    "Tower Bridge": "塔桥", "Westminster Abbey": "威斯敏斯特教堂",
    "London Eye": "伦敦眼", "Borough Market": "博罗市场",
    # New York City
    "Statue of Liberty": "自由女神像", "Empire State Building": "帝国大厦",
    "One World Trade Center": "世界贸易中心一号楼",
    "Museum of Modern Art": "现代艺术博物馆",
    "Top of the Rock Observation Deck": "巨石之巅观景台",
    "American Museum of Natural History": "美国自然历史博物馆",
    "Metropolitan Museum of Art": "大都会艺术博物馆",
    "Manhattan Bridge": "曼哈顿大桥", "Vessel": "容器",
    "Woolworth Building": "伍尔沃斯大楼", "Rockefeller Center": "洛克菲勒中心",
    "Central Park": "中央公园", "Times Square": "时代广场",
    "Brooklyn Bridge": "布鲁克林大桥", "High Line": "高线公园",
    # Paris
    "La Tour Eiffel": "埃菲尔铁塔", "Sacré-Cœur": "圣心堂",
    "Opéra Garnier": "加尼叶歌剧院", "Le Palais Royal": "皇家宫殿",
    "Cimetière du Père Lachaise": "拉雪兹神父公墓",
    "Eglise de Saint Sulpice": "圣叙尔比斯教堂",
    "Église de la Madeleine": "玛德莲教堂", "Jardin des Plantes": "植物园",
    "Arènes de Lutèce": "吕特斯竞技场", "Palais du Luxembourg": "卢森堡宫",
    "Château de Vincennes": "万塞讷城堡", "Place de la Concorde": "协和广场",
    "The Louvre": "卢浮宫", "Louvre Museum": "卢浮宫",
    "Musée d'Orsay": "奥赛博物馆", "Notre-Dame de Paris": "巴黎圣母院",
    "Arc de Triomphe": "凯旋门", "Centre Georges Pompidou": "蓬皮杜中心",
    "Sainte-Chapelle": "圣礼拜堂", "Panthéon": "先贤祠",
    # Rome
    "The Pantheon": "万神殿", "Santa Maria sopra Minerva": "密涅瓦圣母堂",
    "St. Peter's Square": "圣彼得广场", "The Vatican Museum": "梵蒂冈博物馆",
    "Piazza Navona": "纳沃纳广场", "St. Peter's Basilica": "圣彼得大教堂",
    "Villa Farnesina": "法尔内西纳别墅", "San Paolo fuori le Mura": "城外圣保罗教堂",
    "Santa Maria in Trastevere": "特拉斯提弗列圣母堂",
    "Castel Sant'Angelo": "圣天使城堡", "Colosseum": "罗马斗兽场",
    "Trevi Fountain": "特雷维喷泉",
    # Seoul
    "Changdeokgung": "昌德宫", "Cheonggyecheon": "清溪川",
    "The National Museum of Korea": "韩国国立中央博物馆", "Jongmyo Shrine": "宗庙",
    "N Seoul Tower": "N首尔塔", "Lotte World": "乐天世界",
    "Bukchon Hanok Village": "北村韩屋村", "Deoksugung": "德寿宫",
    "Lotte World Tower": "乐天世界塔", "Gyeongbokgung": "景福宫",
    "Bongeunsa": "奉恩寺", "Gwanghwamun Plaza": "光化门广场",
    # Singapore
    "Singapore Flyer": "新加坡摩天观景轮", "Haw Par Villa": "虎豹别墅",
    "Merlion": "鱼尾狮", "Universal Studios Singapore": "新加坡环球影城",
    "Esplanade Theatres on the Bay": "滨海艺术中心", "National Art Gallery": "国家美术馆",
    "Pulau Ubin": "乌敏岛", "Istana": "总统府", "Sultan Mosque": "苏丹回教堂",
    "ArtScience Museum": "艺术科学博物馆", "Buddha Tooth Relic Temple": "佛牙寺",
    "Gardens by the Bay": "滨海湾花园", "Marina Bay Sands": "滨海湾金沙",
    # Sydney
    "Sydney Tower": "悉尼塔", "The Art Gallery of New South Wales": "新南威尔士州美术馆",
    "Sydney Opera House": "悉尼歌剧院", "Moore Park": "摩尔公园",
    "St. Mary's Cathedral": "圣玛丽大教堂", "Australian Museum": "澳大利亚博物馆",
    "Queen Victoria Building": "维多利亚女王大厦", "Royal Botanic Gardens": "皇家植物园",
    "Customs House": "海关大楼", "Hyde Park Barracks": "海德公园营房",
    "Bondi Beach": "邦迪海滩", "Sydney Harbour Bridge": "悉尼海港大桥",
    # Tokyo
    "Tokyo Tower": "东京塔", "Tokyo Metropolitan Government Center": "东京都厅",
    "Imperial Palace": "皇居", "National Museum of Western Art": "国立西洋美术馆",
    "Tokyo Skytree": "东京晴空塔", "Yasukuni Shrine": "靖国神社",
    "Sunshine 60": "阳光城60", "Roppongi Hills": "六本木新城",
    "Shinjuku Gyoen National Garden": "新宿御苑", "Tsukiji Outer Market": "筑地场外市场",
    "National Museum of Nature and Science": "国立科学博物馆",
    "Senso-ji": "浅草寺", "Meiji Shrine": "明治神宫",
    # Vienna
    "Schönbrunn Palace": "美泉宫", "Stephansdom": "圣斯蒂芬大教堂",
    "Wiener Secession": "维也纳分离派", "Sankt Marxer Friedhof": "圣马克思公墓",
    "Riesenrad": "巨型摩天轮", "Haus des Meeres": "海洋之家",
    "Wiener Rathaus": "维也纳市政厅", "Kunsthistorisches Museum": "艺术史博物馆",
    "Wiener Philharmoniker": "维也纳爱乐", "Musikverein": "金色大厅",
    "Burgtheater": "城堡剧院", "Heeresgeschichtliches Museum": "军事史博物馆",
    "Belvedere": "美景宫", "Naschmarkt": "纳旭市场",
}

if __name__ == "__main__":
    out = pd.DataFrame(sorted(M.items()), columns=["name", "name_zh"])
    out.to_csv(DATA_PROC / "name_zh.csv", index=False, encoding="utf-8-sig")
    print(out.shape, "->", DATA_PROC / "name_zh.csv")
