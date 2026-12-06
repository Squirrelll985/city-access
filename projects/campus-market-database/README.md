# 校园二手交易平台（数据库实训版）

## 系统截图

**二手交易教学门户**

![二手交易教学门户](docs/screenshots/entry.jpg)

## 本地运行

配置应用中 MySQL 的主机、端口与账号，启动时由 Flyway 初始化教学库。后端执行 `mvn spring-boot:run`，前端执行 `npm ci` 和 `npm run dev`。

运行 Java 后端需要 JDK 17 和 Maven。数据库及 JWT 设置见应用配置。请使用教学实例和演示数据。
