# -*- coding: utf-8 -*-
"""
校园自习室座位预约系统 - 数据统计与可视化
使用 pymysql 连接 MySQL，pandas 处理数据，matplotlib 生成图表
在 PyCharm 中直接运行此脚本
"""

import os
import pymysql
import pandas as pd
import matplotlib.pyplot as plt
import matplotlib
from datetime import datetime

# 设置中文字体，避免图表中文乱码
matplotlib.rcParams['font.sans-serif'] = ['SimHei', 'Microsoft YaHei', 'Arial Unicode MS']
matplotlib.rcParams['axes.unicode_minus'] = False

# 数据库连接配置
DB_CONFIG = {
    'host': 'localhost',
    'port': 3306,
    'user': 'root',
    'password': '123456',
    'database': 'study_room_system',
    'charset': 'utf8mb4'
}

OUTPUT_DIR = os.path.join(os.path.dirname(__file__), 'output')


def get_connection():
    """获取数据库连接"""
    return pymysql.connect(**DB_CONFIG)


def ensure_output_dir():
    """确保输出目录存在"""
    os.makedirs(OUTPUT_DIR, exist_ok=True)


def plot_room_hot_bar(conn):
    """1. 各自习室预约次数柱状图"""
    sql = """
        SELECT sr.name AS room_name, COUNT(r.id) AS reservation_count
        FROM study_rooms sr
        LEFT JOIN reservations r ON sr.id = r.room_id AND r.status != 'CANCELLED'
        GROUP BY sr.id, sr.name
        ORDER BY reservation_count DESC
    """
    df = pd.read_sql(sql, conn)

    plt.figure(figsize=(10, 6))
    bars = plt.bar(df['room_name'], df['reservation_count'], color='#2563eb', edgecolor='white')
    plt.title('各自习室预约次数统计', fontsize=16, fontweight='bold')
    plt.xlabel('自习室')
    plt.ylabel('预约次数')
    plt.xticks(rotation=15, ha='right')
    for bar in bars:
        height = bar.get_height()
        plt.text(bar.get_x() + bar.get_width() / 2., height,
                 f'{int(height)}', ha='center', va='bottom', fontsize=11)
    plt.tight_layout()
    plt.savefig(os.path.join(OUTPUT_DIR, 'room_hot_bar.png'), dpi=150)
    plt.close()
    print('已生成: room_hot_bar.png')
    return df


def plot_seat_status_pie(conn):
    """2. 座位状态分布饼图"""
    sql = """
        SELECT status, COUNT(*) AS count
        FROM seats
        GROUP BY status
    """
    df = pd.read_sql(sql, conn)
    label_map = {'NORMAL': '正常', 'REPAIR': '维修中'}
    df['label'] = df['status'].map(label_map).fillna(df['status'])
    colors = ['#16a34a', '#9ca3af']

    plt.figure(figsize=(8, 8))
    plt.pie(df['count'], labels=df['label'], autopct='%1.1f%%',
            colors=colors[:len(df)], startangle=90, textprops={'fontsize': 13})
    plt.title('座位状态分布', fontsize=16, fontweight='bold')
    plt.tight_layout()
    plt.savefig(os.path.join(OUTPUT_DIR, 'seat_status_pie.png'), dpi=150)
    plt.close()
    print('已生成: seat_status_pie.png')
    return df


def plot_daily_trend_line(conn):
    """3. 每日预约趋势折线图"""
    sql = """
        SELECT reserve_date, COUNT(*) AS count
        FROM reservations
        WHERE status != 'CANCELLED'
        GROUP BY reserve_date
        ORDER BY reserve_date
    """
    df = pd.read_sql(sql, conn)
    df['reserve_date'] = pd.to_datetime(df['reserve_date'])

    plt.figure(figsize=(12, 6))
    plt.plot(df['reserve_date'], df['count'], marker='o', color='#2563eb',
             linewidth=2, markersize=8)
    plt.fill_between(df['reserve_date'], df['count'], alpha=0.1, color='#2563eb')
    plt.title('每日预约趋势', fontsize=16, fontweight='bold')
    plt.xlabel('日期')
    plt.ylabel('预约数量')
    plt.grid(True, alpha=0.3)
    plt.xticks(rotation=30, ha='right')
    plt.tight_layout()
    plt.savefig(os.path.join(OUTPUT_DIR, 'daily_trend_line.png'), dpi=150)
    plt.close()
    print('已生成: daily_trend_line.png')
    return df


def plot_peak_hours(conn):
    """4. 高峰时段统计图"""
    sql = """
        SELECT HOUR(start_time) AS hour, COUNT(*) AS count
        FROM reservations
        WHERE status != 'CANCELLED'
        GROUP BY HOUR(start_time)
        ORDER BY hour
    """
    df = pd.read_sql(sql, conn)
    df['time_label'] = df['hour'].apply(lambda h: f'{h:02d}:00')

    plt.figure(figsize=(12, 6))
    colors = ['#dc2626' if c == df['count'].max() else '#2563eb' for c in df['count']]
    bars = plt.bar(df['time_label'], df['count'], color=colors, edgecolor='white')
    plt.title('高峰时段预约统计', fontsize=16, fontweight='bold')
    plt.xlabel('时段（开始时间）')
    plt.ylabel('预约数量')
    plt.xticks(rotation=45, ha='right')
    for bar in bars:
        height = bar.get_height()
        plt.text(bar.get_x() + bar.get_width() / 2., height,
                 f'{int(height)}', ha='center', va='bottom', fontsize=10)
    plt.tight_layout()
    plt.savefig(os.path.join(OUTPUT_DIR, 'peak_hours_bar.png'), dpi=150)
    plt.close()
    print('已生成: peak_hours_bar.png')
    return df


def generate_report(room_df, seat_df, daily_df, peak_df):
    """生成 HTML 统计报告"""
    total_reservations = daily_df['count'].sum() if not daily_df.empty else 0
    total_seats = seat_df['count'].sum() if not seat_df.empty else 0
    peak_hour = peak_df.loc[peak_df['count'].idxmax(), 'time_label'] if not peak_df.empty else 'N/A'
    hottest_room = room_df.iloc[0]['room_name'] if not room_df.empty else 'N/A'

    html = f"""<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>自习室预约系统 - 数据统计报告</title>
    <style>
        body {{ font-family: 'Microsoft YaHei', sans-serif; max-width: 1000px; margin: 0 auto; padding: 20px; background: #f0f4f8; }}
        h1 {{ color: #1e40af; text-align: center; }}
        h2 {{ color: #2563eb; border-bottom: 2px solid #2563eb; padding-bottom: 8px; }}
        .summary {{ display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin: 20px 0; }}
        .card {{ background: white; border-radius: 12px; padding: 20px; text-align: center; box-shadow: 0 2px 8px rgba(0,0,0,0.1); }}
        .card .value {{ font-size: 28px; font-weight: bold; color: #2563eb; }}
        .card .label {{ color: #6b7280; margin-top: 4px; }}
        .chart {{ background: white; border-radius: 12px; padding: 16px; margin: 16px 0; box-shadow: 0 2px 8px rgba(0,0,0,0.1); text-align: center; }}
        .chart img {{ max-width: 100%; height: auto; }}
        .footer {{ text-align: center; color: #9ca3af; margin-top: 30px; font-size: 13px; }}
    </style>
</head>
<body>
    <h1>校园自习室座位预约系统 - 数据统计报告</h1>
    <p style="text-align:center;color:#6b7280">生成时间：{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}</p>

    <div class="summary">
        <div class="card"><div class="value">{total_reservations}</div><div class="label">总预约次数</div></div>
        <div class="card"><div class="value">{total_seats}</div><div class="label">座位总数</div></div>
        <div class="card"><div class="value">{hottest_room}</div><div class="label">最热门自习室</div></div>
        <div class="card"><div class="value">{peak_hour}</div><div class="label">高峰时段</div></div>
    </div>

    <h2>各自习室预约次数</h2>
    <div class="chart"><img src="room_hot_bar.png" alt="各自习室预约次数柱状图"></div>

    <h2>座位状态分布</h2>
    <div class="chart"><img src="seat_status_pie.png" alt="座位状态分布饼图"></div>

    <h2>每日预约趋势</h2>
    <div class="chart"><img src="daily_trend_line.png" alt="每日预约趋势折线图"></div>

    <h2>高峰时段统计</h2>
    <div class="chart"><img src="peak_hours_bar.png" alt="高峰时段统计图"></div>

    <div class="footer">校园自习室座位预约系统 · 课程设计项目 · Python 数据分析模块</div>
</body>
</html>"""

    report_path = os.path.join(OUTPUT_DIR, 'report.html')
    with open(report_path, 'w', encoding='utf-8') as f:
        f.write(html)
    print(f'已生成: report.html')
    return report_path


def main():
    """主函数：连接数据库，生成所有图表和报告"""
    print('=' * 50)
    print('  校园自习室座位预约系统 - 数据分析')
    print('=' * 50)

    ensure_output_dir()

    try:
        conn = get_connection()
        print('数据库连接成功\n')

        room_df = plot_room_hot_bar(conn)
        seat_df = plot_seat_status_pie(conn)
        daily_df = plot_daily_trend_line(conn)
        peak_df = plot_peak_hours(conn)

        report_path = generate_report(room_df, seat_df, daily_df, peak_df)

        conn.close()
        print(f'\n全部完成！请打开: {report_path}')
    except Exception as e:
        print(f'\n错误: {e}')
        print('请确认 MySQL 已启动，且已执行 sql/init.sql 初始化数据库。')


if __name__ == '__main__':
    main()
