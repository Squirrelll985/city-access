# 惠家政 · 家政服务预约平台

10 月归档的网站项目教学版。

## 系统截图

**平台首页**

![平台首页](docs/screenshots/entry.jpg)

**预约系统登录页**

![预约系统登录页](docs/screenshots/login.jpg)

## 启动 Java 服务

使用 JDK 17 与 Maven，从仓库根目录执行。

创建教学库 home_service_course。使用 MySQL 客户端导入适用的建表脚本：database/home_service.sql。默认库名由 DB_NAME 控制。

~~~powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = Read-Host "本地 MySQL 密码" -MaskInput
cd backend
mvn spring-boot:run
~~~

地址和端口见启动日志。

## 启动 Web 界面 frontend

~~~powershell
cd frontend
npm ci
npm run dev
~~~

浏览器打开前端命令打印的地址。与后端联调时参考前端代理配置。

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 演示账号

如果启用了自动初始化，在启动 Java 服务的同一个终端设置 DEMO_ACCOUNT_PASSWORD。账号名以初始化类为准，初始密码请设为本次实验独有的值。
