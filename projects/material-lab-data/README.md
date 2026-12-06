# 材料实验数据记录与分析系统

## 系统截图

**实验数据平台登录页**

![实验数据平台登录页](docs/screenshots/entry.jpg)

## 本地运行

用 MySQL 8 导入 `sql/init.sql`，配置数据库和 JWT 密钥。后端执行 `mvn spring-boot:run`，前端执行 `npm ci` 和 `npm run dev`。

运行 Java 后端需要 JDK 17 和 Maven。数据库及 JWT 设置见应用配置。请使用教学实例和演示数据。
