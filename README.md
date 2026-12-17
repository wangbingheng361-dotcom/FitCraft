# 轻塑 FitCraft

练 + 吃一体化的减脂健身微信小程序：身体档案与代谢指标、食材库与饮食评估、训练计划、减脂方案。

| 目录 | 说明 |
|---|---|
| `backend/` | Java 25 + Spring Boot 4 + MyBatis-Flex + MySQL + Redis + MapStruct，DDD 多模块 |
| `frontend/` | uni-app（Vue 3 + TypeScript）微信小程序，H5 用于本地调试 |
| `docs/prototype/` | 交互原型源码，业务规则参考 |

开发规范、分层约定、构建与检查命令见 [AGENTS.md](AGENTS.md)，待办与进度见 [TODO.md](TODO.md)。

## 快速开始

需要 JDK 25、Maven 3.9+、MySQL 8.4+、Redis 7+、Node 20+。

```bash
# 后端：构建并以 dev profile 启动（连本机 MySQL / Redis，开启登录桩）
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

小程序调试：`npm run dev:mp-weixin`，用微信开发者工具导入 `frontend/dist/dev/mp-weixin`。真实微信登录需要在 `frontend/src/manifest.json` 填 AppID，并通过环境变量 `FITCRAFT_WECHAT_APP_ID`、`FITCRAFT_WECHAT_APP_SECRET` 给后端配置凭据。

## 容器构建（微信云托管）

后端提供多阶段构建的 `backend/Dockerfile`（默认监听 `8080`、启用 `prod` profile 关闭 Swagger、非 root 运行）：

- 微信云托管配置：**目标目录** 填 `backend`，**Dockerfile 名称** 填 `Dockerfile`，**端口** 填 `8080`。
- 必须通过云托管环境变量注入：`FITCRAFT_DB_HOST`、`FITCRAFT_DB_PORT`、`FITCRAFT_DB_NAME`、`FITCRAFT_DB_USERNAME`、`FITCRAFT_DB_PASSWORD`、`FITCRAFT_REDIS_HOST`、`FITCRAFT_REDIS_PORT`、`FITCRAFT_REDIS_PASSWORD`、`FITCRAFT_WECHAT_APP_ID`、`FITCRAFT_WECHAT_APP_SECRET`。
