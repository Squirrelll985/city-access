# 停车场管理系统

10 月归档的网站项目教学版。

## 系统截图

**停车场管理**

![停车场管理](docs/screenshots/lots.jpg)

**车位管理**

![车位管理](docs/screenshots/spaces.jpg)

## 启动 Java 服务

使用 JDK 17 与 Maven，从仓库根目录执行。

创建教学库 parking_db_course。使用 MySQL 客户端导入适用的建表脚本：sql/parking_system.sql。默认库名由 DB_NAME 控制。

~~~powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = Read-Host "本地 MySQL 密码" -MaskInput
$env:DEMO_ADMIN_PASSWORD = Read-Host "设置本地演示密码" -MaskInput
mvn spring-boot:run
~~~

地址和端口见启动日志。

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 课堂数据准备

仓库提供可公开的源码和结构文件。使用完整菜单、历史记录或角色功能时，请先准备相应的教学账号、主数据和业务记录。

## 近期功能更新

入场登记以数据库状态占用空闲车位，同时到达的请求只允许一条有效登记。结算成功后才释放车位，重复结算会被拒绝。

### 操作截图

**停车中记录筛选**

![停车中记录筛选](docs/screenshots/workflow-filter.webp)

**入场登记与空闲车位**

![入场登记与空闲车位](docs/screenshots/workflow-entry.webp)

**停车结算记录**

![停车结算记录](docs/screenshots/workflow-settlement.webp)
