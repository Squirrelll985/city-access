# 计算机专业新闻网站

发布的是 Flask 页面、业务逻辑和可公开建表脚本。初始化后可自行添加原创教学新闻，文档、报道正文和原图不在仓库内。

## 系统截图

**新建站点首页**

![新建站点首页](docs/screenshots/home.jpg)

## 本地运行

~~~powershell
python -m pip install -r requirements.txt
python -m flask --app app init-db
python app.py
~~~

浏览器访问启动日志显示的本地地址。

默认使用 SQLite。首次运行时初始化结构，新闻和账号数据从空库开始。
