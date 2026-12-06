# 实验室安全规范智能问答系统

10 月归档的网站项目教学版。

## 系统截图

**移动端首页**

![移动端首页](docs/screenshots/home.jpg)

**智能问答入口**

![智能问答入口](docs/screenshots/chat.jpg)

## 启动 Java 服务

使用 JDK 17 与 Maven，从仓库根目录执行。

创建教学库 lab_safety_qa_course。使用 MySQL 客户端导入适用的建表脚本：sql/lab_safety_qa.sql。默认库名由 DB_NAME 控制。

~~~powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = Read-Host "本地 MySQL 密码" -MaskInput
$env:JWT_SECRET = [Guid]::NewGuid().ToString("N") + [Guid]::NewGuid().ToString("N")
cd backend
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
~~~

地址和端口见启动日志。

## 启动 Web 界面 admin-web

~~~powershell
cd admin-web
npm ci
npm run dev
~~~

浏览器打开前端命令打印的地址。与后端联调时参考前端代理配置。

## 启动 Web 界面 h5-web

~~~powershell
cd h5-web
npm ci
npm run dev
~~~

浏览器打开前端命令打印的地址。与后端联调时参考前端代理配置。

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 演示账号

如果启用了自动初始化，在启动 Java 服务的同一个终端设置 DEMO_ACCOUNT_PASSWORD。账号名以初始化类为准，初始密码请设为本次实验独有的值。
