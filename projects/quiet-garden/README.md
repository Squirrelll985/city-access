# 静园 · 自习室预约管理

11 月归档的网站项目教学版。

## 系统截图

**后台数据概览**

![后台数据概览](docs/screenshots/dashboard.jpg)

**自习室管理**

![自习室管理](docs/screenshots/rooms.jpg)

**后台座位管理**

![后台座位管理](docs/screenshots/seats.jpg)

## 本地运行

~~~powershell
npm test
$env:DEMO_ADMIN_PASSWORD = Read-Host '设置首次启动的本地管理员密码（至少 12 位）' -MaskInput
npm start
~~~

使用支持 node:sqlite 的 Node.js 22 以上版本，访问 http://127.0.0.1:3000/admin/ 。

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。
