# 高校智慧互动社区系统

## 系统截图

**智慧社区登录页**

![智慧社区登录页](docs/screenshots/login.jpg)

**社区账号注册**

![社区账号注册](docs/screenshots/register.jpg)

## 本地运行

在单独的 MySQL 教学实例中依次导入 `backend/src/main/resources/sql/schema.sql` 与 `data.sql`。配置数据库和 JWT 密钥。后端执行 `mvn spring-boot:run`，前端执行 `npm ci` 和 `npm run dev`。

运行 Java 后端需要 JDK 17 和 Maven。数据库及 JWT 设置见应用配置。请使用教学实例和演示数据。
