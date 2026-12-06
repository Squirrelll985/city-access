# 喵趣 · 宠物猫综合服务平台

11 月归档的网站项目教学版。

## 系统截图

**管理后台登录页**

![管理后台登录页](docs/screenshots/admin-entry.jpg)

## 启动 Java 服务

使用 JDK 17 与 Maven，从仓库根目录执行。

创建教学库 pet_cat_course。使用 MySQL 客户端导入适用的建表脚本：sql/pet_cat_schema.sql。默认库名由 DB_NAME 控制。

~~~powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = Read-Host "本地 MySQL 密码" -MaskInput
$env:JWT_SECRET = [Guid]::NewGuid().ToString("N") + [Guid]::NewGuid().ToString("N")
cd pet-cat-server
mvn spring-boot:run
~~~

地址和端口见启动日志。

## 启动 Web 界面 pet-cat-admin

~~~powershell
cd pet-cat-admin
npm ci
npm run dev
~~~

浏览器打开前端命令打印的地址。与后端联调时参考前端代理配置。

## 启动 Web 界面 pet-cat-web

~~~powershell
cd pet-cat-web
npm ci
npm run dev
~~~

浏览器打开前端命令打印的地址。与后端联调时参考前端代理配置。

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 课堂数据准备

仓库提供可公开的源码和结构文件。使用完整菜单、历史记录或角色功能时，请先准备相应的教学账号、主数据和业务记录。
