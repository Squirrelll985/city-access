# 生活记账助手

Vue 2、Spring Boot 3 与 MySQL 8 的教学项目，覆盖账单、分类、预算与提醒。AI 问答需自行配置模型服务。

## 系统截图

**应用登录页**

![应用登录页](docs/screenshots/entry.jpg)

## 启动

1. 使用 MySQL 8 执行 `database/schema.sql`。
2. 在 `backend` 目录设置 `MYSQL_PASSWORD` 和 `JWT_SECRET`，执行 `mvn spring-boot:run`。
3. 在 `frontend` 目录执行 `npm ci` 和 `npm run serve`，按日志中的地址打开页面。

后端配置位于 `backend/src/main/resources/application.yml`。本地验收可先注册演示用户，再添加一笔支出并查看分类统计。
