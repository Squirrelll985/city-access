# 城市社区生活圈可达性分析系统

10 月归档的网站项目教学版。

## 系统截图

**社区生活圈总览**

![社区生活圈总览](docs/screenshots/city-access-dashboard.jpg)

**步行范围与服务覆盖**

![步行范围与服务覆盖](docs/screenshots/city-access-coverage.jpg)

**设施选址模拟**

![设施选址模拟](docs/screenshots/city-access-simulation.jpg)

## Python 环境与运行

~~~powershell
python -m pip install -r requirements.txt
python scripts/build_demo_data.py
python app.py
~~~

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 数据说明

由项目生成的缓存和分析结果放在本地。需要外部数据或模型时，按运行入口的输入说明准备你可以使用的数据，再生成结果。
