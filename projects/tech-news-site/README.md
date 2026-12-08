# 计算机专业新闻网站

发布的是 Flask 页面、业务逻辑和可公开建表脚本。初始化后可自行添加原创教学新闻，文档、报道正文和原图不在仓库内。

## 系统截图

**专业新闻与通知**

头条、通知与最近发布按阅读优先级组织，内容来自本地教学数据。

![专业新闻与通知](docs/screenshots/workspace-home.webp)

**新闻阅读页**

核对正文、来源和发布时间。

![新闻阅读页](docs/screenshots/workspace-detail.webp)

**通知栏目**

单独查看同一栏目下的报道和通知。

![通知栏目](docs/screenshots/workspace-category.webp)

**站内关键词检索**

按关键词查找教学内容，并查看命中条目。

![站内关键词检索](docs/screenshots/workspace-search.webp)

**留言板**

进入留言页，查看反馈入口。

![留言板](docs/screenshots/workspace-message.webp)

**关于与站点栏目**

查看项目介绍与相关栏目入口。

![关于与站点栏目](docs/screenshots/workspace-about.webp)

**手机端专业新闻**

在手机上依次阅读头条、公告和最新文章。

![手机端专业新闻](docs/screenshots/workspace-mobile.webp)

## 本地运行

~~~powershell
python -m pip install -r requirements.txt
python -m flask --app app init-db
python app.py
~~~

浏览器访问启动日志显示的本地地址。

默认使用 SQLite。首次运行时初始化结构，新闻和账号数据从空库开始。

## 近期功能更新

新闻检索支持关键词、栏目和浏览量排序。分页保留筛选，百分号和下划线按字面查询，SQLite 和 MySQL 使用相同的筛选行为。

### 操作截图

**栏目与浏览量筛选**

![栏目与浏览量筛选](docs/screenshots/workflow-filters.webp)

**保留筛选的结果分页**

![保留筛选的结果分页](docs/screenshots/workflow-pagination.webp)

**手机端新闻搜索**

![手机端新闻搜索](docs/screenshots/workflow-mobile.webp)
