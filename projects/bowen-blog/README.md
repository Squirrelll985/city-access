# 博文轩 · 博客管理系统

10 月归档的网站项目教学版。

## 系统截图

**博客后台登录页**

![博客后台登录页](docs/screenshots/login.jpg)

## Servlet 部署

~~~powershell
mvn package
~~~

使用 pom.xml 中对应版本的 Servlet 容器部署 target 目录生成的 WAR。

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 数据源

在启动 Servlet 容器的环境中设置 DB_URL、DB_USERNAME 和 DB_PASSWORD。该项目沿用原有的 MySQL 表结构和部署方式，先准备独立的教学数据库。

## 课堂数据准备

仓库提供可公开的源码和结构文件。使用完整菜单、历史记录或角色功能时，请先准备相应的教学账号、主数据和业务记录。
