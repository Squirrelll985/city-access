# 校园自习室座位预约系统（Java Web）

## 系统截图

**管理员自习室管理**

![管理员自习室管理](docs/screenshots/admin.jpg)

**系统登录页**

![系统登录页](docs/screenshots/login.jpg)

**学生注册页**

![学生注册页](docs/screenshots/register.jpg)

## 本地运行

在隔离的 MySQL 8 实例导入 `sql/init.sql`。通过 `SEAT_DB_URL`、`SEAT_DB_USER`、`SEAT_DB_PASSWORD` 配置数据库。从 Maven Central 获取 MySQL Connector/J 8.3.0 放入 `backend/lib/mysql-connector-j-8.3.0.jar`，再按下方命令运行。

~~~powershell
cd backend
$sources = Get-ChildItem src -Recurse -Filter *.java | ForEach-Object FullName
javac -encoding UTF-8 -d bin $sources
java -cp "bin;lib/mysql-connector-j-8.3.0.jar" Main
~~~

根据后端启动日志打开对应的本地页面。
