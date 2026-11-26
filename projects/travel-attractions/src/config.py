"""Project-wide configuration: paths and the 12 destination cities."""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA_RAW = ROOT / "data" / "raw"
DATA_PROC = ROOT / "data" / "processed"
OUT_FIG = ROOT / "outputs" / "figures"
OUT_TAB = ROOT / "outputs" / "tables"
OUT_MODEL = ROOT / "outputs" / "models"
OUT_DEMO = ROOT / "outputs" / "demo"
REPORT = ROOT / "report"
for _p in (DATA_RAW, DATA_PROC, OUT_FIG, OUT_TAB, OUT_MODEL, OUT_DEMO, REPORT):
    _p.mkdir(parents=True, exist_ok=True)

# Wikidata classes used to define "attraction". Each tuple: (QID, internal category)
ATTRACTION_CLASSES = [
    ("Q570116", "landmark"),      # tourist attraction
    ("Q33506", "museum"),         # museum
    ("Q207694", "museum"),        # art museum
    ("Q167358", "museum"),        # history museum
    ("Q4989906", "monument"),     # monument
    ("Q5003624", "monument"),     # memorial
    ("Q179700", "monument"),      # statue
    ("Q2319498", "landmark"),     # landmark
    ("Q16970", "church"),         # church building
    ("Q2977", "church"),          # cathedral
    ("Q163687", "church"),        # basilica
    ("Q32815", "church"),         # mosque
    ("Q34627", "church"),         # synagogue
    ("Q44539", "church"),         # temple
    ("Q44613", "church"),         # monastery
    ("Q160742", "church"),        # abbey
    ("Q23413", "castle"),         # castle
    ("Q16560", "castle"),         # palace
    ("Q57821", "castle"),         # fortification
    ("Q12518", "tower"),          # tower
    ("Q1440300", "tower"),        # observation tower
    ("Q12280", "bridge"),         # bridge
    ("Q22698", "park"),           # park
    ("Q1107656", "park"),         # garden
    ("Q167346", "park"),          # botanical garden
    ("Q179049", "nature"),        # nature reserve
    ("Q46169", "nature"),         # national park
    ("Q40080", "nature"),         # beach
    ("Q174782", "square"),        # square
    ("Q132510", "square"),        # market
    ("Q483453", "monument"),      # fountain
    ("Q358", "landmark"),         # historic site
    ("Q839954", "landmark"),      # archaeological site
    ("Q109607", "landmark"),      # ruins
    ("Q43501", "entertainment"),  # zoo
    ("Q2281788", "entertainment"),# aquarium
    ("Q194195", "entertainment"), # amusement park
    ("Q483110", "entertainment"), # stadium
    ("Q24354", "entertainment"),  # theatre building
    ("Q153562", "entertainment"), # opera house
    ("Q39715", "landmark"),       # lighthouse
    ("Q601796", "viewpoint"),     # scenic viewpoint
]
CLASS_TO_CATEGORY = dict(ATTRACTION_CLASSES)
CLASS_QIDS = [q for q, _ in ATTRACTION_CLASSES]

CITIES = [
    dict(name="Paris", zh="巴黎", country="France", iso3="FRA", qid="Q90",
         bbox=(48.80, 48.92, 2.24, 2.45), center=(48.8566, 2.3522),
         currency="EUR", wv_prefixes=["Paris"]),
    dict(name="London", zh="伦敦", country="United Kingdom", iso3="GBR", qid="Q84",
         bbox=(51.44, 51.56, -0.22, 0.02), center=(51.5074, -0.1278),
         currency="GBP", wv_prefixes=["London"]),
    dict(name="Rome", zh="罗马", country="Italy", iso3="ITA", qid="Q220",
         bbox=(41.78, 42.00, 12.35, 12.65), center=(41.9028, 12.4964),
         currency="EUR", wv_prefixes=["Rome"]),
    dict(name="Barcelona", zh="巴塞罗那", country="Spain", iso3="ESP", qid="Q1492",
         bbox=(41.32, 41.47, 2.05, 2.25), center=(41.3874, 2.1686),
         currency="EUR", wv_prefixes=["Barcelona"]),
    dict(name="Amsterdam", zh="阿姆斯特丹", country="Netherlands", iso3="NLD", qid="Q727",
         bbox=(52.30, 52.42, 4.75, 5.00), center=(52.3676, 4.9041),
         currency="EUR", wv_prefixes=["Amsterdam"]),
    dict(name="Vienna", zh="维也纳", country="Austria", iso3="AUT", qid="Q1741",
         bbox=(48.10, 48.32, 16.20, 16.55), center=(48.2082, 16.3738),
         currency="EUR", wv_prefixes=["Vienna"]),
    dict(name="Tokyo", zh="东京", country="Japan", iso3="JPN", qid="Q1490",
         bbox=(35.60, 35.80, 139.60, 139.85), center=(35.6762, 139.6503),
         currency="JPY", wv_prefixes=["Tokyo"]),
    dict(name="Seoul", zh="首尔", country="South Korea", iso3="KOR", qid="Q8684",
         bbox=(37.45, 37.65, 126.85, 127.15), center=(37.5665, 126.9780),
         currency="KRW", wv_prefixes=["Seoul"]),
    dict(name="Bangkok", zh="曼谷", country="Thailand", iso3="THA", qid="Q1861",
         bbox=(13.65, 13.85, 100.35, 100.65), center=(13.7563, 100.5018),
         currency="THB", wv_prefixes=["Bangkok"]),
    dict(name="Singapore", zh="新加坡", country="Singapore", iso3="SGP", qid="Q334",
         bbox=(1.20, 1.47, 103.60, 104.05), center=(1.3521, 103.8198),
         currency="SGD", wv_prefixes=["Singapore"]),
    dict(name="New York City", zh="纽约", country="United States", iso3="USA", qid="Q60",
         bbox=(40.60, 40.90, -74.10, -73.85), center=(40.7128, -74.0060),
         currency="USD", wv_prefixes=["New York City", "Manhattan", "Brooklyn", "Queens", "The Bronx", "Staten Island"]),
    dict(name="Sydney", zh="悉尼", country="Australia", iso3="AUS", qid="Q3130",
         bbox=(-34.00, -33.75, 151.10, 151.30), center=(-33.8688, 151.2093),
         currency="AUD", wv_prefixes=["Sydney"]),
]
CITY_BY_NAME = {c["name"]: c for c in CITIES}

# Currency symbol -> ISO code, used when parsing Wikivoyage prices
CURRENCY_SYMBOLS = {
    "€": "EUR", "£": "GBP", "$": "USD", "¥": "JPY", "₩": "KRW", "฿": "THB",
    "S$": "SGD", "A$": "AUD", "US$": "USD", "元": "CNY", "CHF": "CHF",
}

RANDOM_STATE = 42
