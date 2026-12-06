# 农产品价格分析平台

10 月归档的网站项目教学版。

## 系统截图

**登录页**

![登录页](docs/screenshots/entry.jpg)

## 启动 Web 界面 frontend

~~~powershell
cd frontend
npm ci
npm run dev
~~~

浏览器打开前端命令打印的地址。与后端联调时参考前端代理配置。

## Python 环境与运行

~~~powershell
python -m pip install -r requirements.txt
python -m sim_gen.generator
python -m uvicorn backend.app.main:app --host 127.0.0.1 --port 8000
~~~

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 本地配置

数据库连接只使用自行配置的本地环境变量。运行前根据源码中的配置变量和教学数据库结构设置凭据。

## 数据说明

由项目生成的缓存和分析结果放在本地。需要外部数据或模型时，按运行入口的输入说明准备你可以使用的数据，再生成结果。
