# 连锁超市销量预测与库存管理系统

11 月归档的网站项目教学版。

## 系统截图

**销量与库存总览**

![销量与库存总览](docs/screenshots/dashboard.jpg)

## 启动 Java 服务

使用 JDK 17 与 Maven，从仓库根目录执行。

先在 MySQL 创建教学库 supermarket_forecast_course，可使用 teaching/ 下的建库 SQL。

~~~powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = Read-Host "本地 MySQL 密码" -MaskInput
$env:DEMO_ACCOUNT_PASSWORD = Read-Host '设置本地教学账号密码' -MaskInput
mvn spring-boot:run
~~~

地址和端口见启动日志。

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 课堂数据准备

仓库提供可公开的源码和结构文件。使用完整菜单、历史记录或角色功能时，请先准备相应的教学账号、主数据和业务记录。
