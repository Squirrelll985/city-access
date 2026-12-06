# 班级图书角借阅管理系统

Java 17、Swing 与 MySQL 8，包含图书管理、借还登记和超期提醒。

## 系统截图

**图书管理**

![图书管理](docs/screenshots/books.jpg)

**学生管理**

![学生管理](docs/screenshots/tab-1.jpg)

**借阅记录**

![借阅记录](docs/screenshots/tab-2.jpg)

**超期提醒**

![超期提醒](docs/screenshots/tab-3.jpg)

**统计分析**

![统计分析](docs/screenshots/tab-4.jpg)

## 启动

在单独的教学数据库环境中执行 `src/main/resources/sql/class_library_db.sql` 初始化结构与演示数据。设置 `CLASS_LIBRARY_DB_USER` 和 `CLASS_LIBRARY_DB_PASSWORD` 后运行：

~~~powershell
mvn compile exec:java -Dexec.mainClass=com.classlibrary.Main
~~~

登录账号可查初始化 SQL 中的管理员记录。教学验收可借出一本有库存的书，核对借阅记录和库存，归还后再次核对。
