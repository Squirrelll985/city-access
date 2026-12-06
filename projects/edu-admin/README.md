# 高校教务综合管理系统

10 月归档的网站项目教学版。

## 系统截图

**成绩统计**

![成绩统计](docs/screenshots/score-statistics.jpg)

## 启动 Java 服务

使用 JDK 17 与 Maven，从仓库根目录执行。

~~~powershell
$env:JWT_SECRET = [Guid]::NewGuid().ToString("N") + [Guid]::NewGuid().ToString("N")
cd backend
$env:DEMO_ACCOUNT_PASSWORD = Read-Host '设置本地教学账号密码' -MaskInput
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
