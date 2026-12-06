# 校园食堂点单微信小程序

## 本地运行

用 MySQL 8 建立 `canteen` 教学库。配置数据库后，在 `backend` 执行 `mvn spring-boot:run`。如需结构或演示记录，按应用配置检查 `backend/src/main/resources` 中的 schema.sql 和 data.sql。在微信开发者工具导入项目根目录，使用自己的 AppID 或测试号，并按 `miniprogram/utils/config.js` 配置教学接口地址。

运行 Java 后端需要 JDK 17 和 Maven。数据库及 JWT 设置见应用配置。请使用教学实例和演示数据。
