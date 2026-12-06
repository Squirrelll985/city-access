# 学生信息管理系统

11 月归档的网站项目教学版。

## 系统截图

**系统登录页**

![系统登录页](docs/screenshots/login.jpg)

**学生账号注册**

![学生账号注册](docs/screenshots/register.jpg)

## 启动 Java 服务

使用 JDK 17 与 Maven，从仓库根目录执行。

创建教学库 student_ms_course。使用 MySQL 客户端导入适用的建表脚本：sql/student_ms.sql。默认库名由 DB_NAME 控制。

~~~powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = Read-Host "本地 MySQL 密码" -MaskInput
mvn spring-boot:run
~~~

地址和端口见启动日志。

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 课堂数据准备

仓库提供可公开的源码和结构文件。使用完整菜单、历史记录或角色功能时，请先准备相应的教学账号、主数据和业务记录。
