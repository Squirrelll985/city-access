"""Live weather from Open-Meteo (current conditions + 7-day forecast)."""
from __future__ import annotations

import requests

WMO = {
    0: "晴", 1: "大部晴朗", 2: "多云", 3: "阴", 45: "雾", 48: "雾凇",
    51: "小毛毛雨", 53: "毛毛雨", 55: "大毛毛雨", 56: "冻毛毛雨", 57: "冻毛毛雨",
    61: "小雨", 63: "中雨", 65: "大雨", 66: "冻雨", 67: "冻雨",
    71: "小雪", 73: "中雪", 75: "大雪", 77: "雪粒",
    80: "阵雨", 81: "强阵雨", 82: "暴雨", 85: "阵雪", 86: "强阵雪",
    95: "雷雨", 96: "雷雨伴冰雹", 99: "强雷雨伴冰雹",
}


def wmo_desc(code) -> str:
    try:
        return WMO.get(int(code), "未知天气")
    except (TypeError, ValueError):
        return "未知天气"


def get_forecast(lat: float, lon: float, days: int = 7) -> dict | None:
    """Return current weather and a daily forecast, or None on failure."""
    params = {
        "latitude": lat, "longitude": lon, "timezone": "auto",
        "forecast_days": days,
        "current": "temperature_2m,relative_humidity_2m,apparent_temperature,"
                   "precipitation,weather_code,wind_speed_10m",
        "daily": "weather_code,temperature_2m_max,temperature_2m_min,"
                 "precipitation_probability_max,wind_speed_10m_max",
    }
    try:
        r = requests.get("https://api.open-meteo.com/v1/forecast", params=params, timeout=20)
        r.raise_for_status()
        j = r.json()
    except Exception:
        return None

    cur = j.get("current", {})
    d = j.get("daily", {})
    daily = []
    for i, date in enumerate(d.get("time", [])):
        daily.append({
            "date": date,
            "code": d["weather_code"][i],
            "desc": wmo_desc(d["weather_code"][i]),
            "tmax": d["temperature_2m_max"][i],
            "tmin": d["temperature_2m_min"][i],
            "rain_prob": d["precipitation_probability_max"][i],
            "wind": d["wind_speed_10m_max"][i],
        })
    return {
        "current": {
            "temp": cur.get("temperature_2m"),
            "feels": cur.get("apparent_temperature"),
            "humidity": cur.get("relative_humidity_2m"),
            "precip": cur.get("precipitation"),
            "wind": cur.get("wind_speed_10m"),
            "code": cur.get("weather_code"),
            "desc": wmo_desc(cur.get("weather_code")),
        },
        "daily": daily,
        "source": "Open-Meteo",
    }
