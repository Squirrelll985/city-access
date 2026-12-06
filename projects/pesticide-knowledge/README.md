# 农安智库 · 农药知识数据库管理系统

10 月归档的网站项目教学版。

## 系统截图

**教学数据综合概览**

![教学数据综合概览](docs/screenshots/entry.jpg)

## 本地运行

~~~powershell
npm ci
npm run check
npm start
~~~

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 本地配置

数据库连接只使用自行配置的本地环境变量。运行前根据源码中的配置变量和教学数据库结构设置凭据。

## 数据库

在本地 MySQL 中导入 schema.sql，根据需要准备教学记录。设置 DB_HOST、DB_PORT、DB_USER、DB_PASSWORD、DB_NAME 后启动服务。案例数据用于网页及数据库练习。
