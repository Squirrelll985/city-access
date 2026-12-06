# 校园智能食堂推荐系统

用合成评分练习矩阵分解、神经协同过滤和推荐结果展示。

## 系统截图

**推荐结果与评分统计**

![推荐结果与评分统计](docs/screenshots/dashboard.jpg)

**学生登录页**

![学生登录页](docs/screenshots/login.jpg)

## 运行

准备 Python 3.11+ 和独立的教学 MySQL 数据库。通过环境变量 `MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_USER`、`MYSQL_PASSWORD` 和 `MYSQL_DB` 配置数据库，默认数据库名为 `campus_canteen`。初始化会重建教学数据。

~~~powershell
python -m pip install -r requirements.txt
python data/generate_data.py
python src/collection/preprocess.py
python src/model/train.py
python src/web/init_db.py
python src/web/app.py
~~~

访问启动日志中的本地地址。可用学生教学账号 `2024000001` / `123456` 查看推荐，或用 `admin` / `admin123` 查看管理页面。
