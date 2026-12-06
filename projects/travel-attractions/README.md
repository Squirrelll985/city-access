# 海外旅游景点热度分析与智能行程规划

11 月归档的网站项目教学版。

## 系统截图

**热门景点地图**

![热门景点地图](docs/screenshots/map.jpg)

**出游天气视图**

![出游天气视图](docs/screenshots/weather.jpg)

**模型表现与分析**

![模型表现与分析](docs/screenshots/model.jpg)

## Python 环境与运行

~~~powershell
python -m pip install -r requirements.txt
python run_all.py --quick
python -m streamlit run app/streamlit_app.py --server.address 127.0.0.1
~~~

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 数据说明

由项目生成的缓存和分析结果放在本地。需要外部数据或模型时，按运行入口的输入说明准备你可以使用的数据，再生成结果。
