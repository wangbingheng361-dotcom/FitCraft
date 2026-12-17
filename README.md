# 轻塑 FitCraft

练 + 吃一体化的减脂健身微信小程序：身体档案与代谢指标、食材库与饮食评估、训练计划、减脂方案。

| 目录 | 说明 |
|---|---|
| `backend/` | Java 25 + Spring Boot 4 + MyBatis-Flex + MySQL + MapStruct，DDD 多模块 |
| `frontend/` | uni-app（Vue 3 + TypeScript）微信小程序，H5 用于本地调试 |
| `docs/prototype/` | 交互原型源码，业务规则参考 |

开发规范、分层约定、构建与检查命令见 [AGENTS.md](AGENTS.md)，待办与进度见 [TODO.md](TODO.md)。

## 快速开始

需要 JDK 25、Maven 3.9+、MySQL 8.4+、Node 20+。

```bash
# 后端：构建并以 dev profile 启动（连本机 MySQL，开启登录桩）
cd backend
mvn install
java -jar fitcraft-bootstrap/target/fitcraft.jar --spring.profiles.active=dev
```

```bash
# 前端：浏览器调试
cd frontend
npm install
npm run dev:h5
```

小程序调试：`npm run dev:mp-weixin`，用微信开发者工具导入 `frontend/dist/dev/mp-weixin`，请求本地后端（开发者工具里需勾选「不校验合法域名」）。

小程序生产包：`npm run build:mp-weixin`，导入 `frontend/dist/build/mp-weixin`。生产包经 `wx.cloud.callContainer` 访问微信云托管（环境 ID 与服务名见 `frontend/.env.production`），无需配置服务器域名；小程序后台「设置 → 功能设置 → 基础库最低版本」须设为 2.23.0 及以上。AppID 已填在 `frontend/src/manifest.json`。

## 容器构建（微信云托管）

后端提供多阶段构建的 `backend/Dockerfile`（默认监听 `8080`、启用 `prod` profile 关闭 Swagger、非 root 运行）：

- 微信云托管配置：**目标目录** 填 `backend`，**Dockerfile 名称** 填 `Dockerfile`，**端口** 填 `8080`。
- 必须通过云托管环境变量注入：`FITCRAFT_DB_HOST`、`FITCRAFT_DB_PORT`、`FITCRAFT_DB_NAME`、`FITCRAFT_DB_USERNAME`、`FITCRAFT_DB_PASSWORD`、`FITCRAFT_WECHAT_APP_ID`、`FITCRAFT_WECHAT_APP_SECRET`。
- 云托管 MySQL 选 **8.0**（迁移脚本使用 `utf8mb4_0900_ai_ci`，5.7 不支持）。实例默认字符集是 `utf8`，首次部署前先手动建库：`CREATE DATABASE fitcraft DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;`，表结构由 Flyway 在启动时创建。
- 「云调用 → 开放接口服务」开关必须保持打开：`prod` profile 经它以 HTTP 调用 `api.weixin.qq.com`（容器内的 HTTPS 证书是平台自签的，JDK 不信任），原因见 `application-prod.yml`。
