# TODO

项目待办的唯一清单。规则依据见 [AGENTS.md](AGENTS.md)，业务规则参考 [docs/prototype](docs/prototype/README.md)。

**维护方式**
- 完成一项就勾选，并和对应代码放在同一个提交里。
- 业务任务注明对应的原型规则（`engine.js` 函数或 `data.js` 常量）。原型和本清单不一致时，以原型为准，并修正本清单。
- 优先级：**P0** 阻塞日常开发 · **P1** 下一阶段核心功能 · **P2** 完整体验 · **P3** 上线前必须完成。

最后更新：2026-12-15

---

## P0 环境与工程基础

- [ ] IDEA：把本项目 Maven 设置中的 User settings file 覆盖为 `backend/.mvn/central-settings.xml`，并把 `backend/pom.xml` 添加为 Maven 项目（本机操作，原因见 CLAUDE.md）
- [ ] 前端重新执行 `npm install`（迁移文件夹后 `node_modules` 没有复制）
- [ ] 配置远程仓库并推送 `main`
- [ ] 在微信开发者工具里跑通 `mp-weixin`：底部导航、接口请求、食材图片、表单选择器，记录与 H5 的差异
- [ ] 接入真实微信登录：`manifest.json` 填 AppID，后端通过环境变量注入 AppID / AppSecret，确认非 dev 环境的登录桩是关闭的
- [ ] 持续集成：提交和合并请求时执行 `mvn verify` 与 `npm run type-check`（平台待定）
- [ ] 集成测试：用 Testcontainers 启动 MySQL 和 Redis，覆盖 Flyway 迁移、各仓储读写、会话 TTL，并在 AGENTS.md §12 补充运行方式
- [ ] 前端规范机检：ESLint + Prettier（目前只有 `vue-tsc` 类型检查）
- [ ] 前端单元测试基建（Vitest）：先覆盖 `api/http.ts` 的自动登录与 401 重试、各 store

## P1 减脂方案 plan（下一步：「今日」页的目标都依赖它）

**领域模型**
- [ ] 饮食策略 `DIET_STRATEGIES`：均衡控卡 / 碳水循环 / 16+8 轻断食 / 干净微盈余；每种策略定义训练日、休息日的缺口增量和碳水占比
- [ ] 训练类型与每周课表：7 天，每天一种训练类型（类型定义见 training）
- [ ] 方案聚合：目标（减脂 / 增肌）、周期周数、饮食策略、热量缺口、目标周降、单次时长、强度、每周课表、分周阶段说明
- [ ] 5 套内置方案 `BUILTIN_PLANS` 通过 Flyway 迁移导入：28天科学温和减脂、28天大基数护膝燃脂、职场30分钟高效塑形、居家无器械紧致塑形、干净微增肌与线条重塑
- [ ] 每日目标 `calcDayTargets`：
  - 目标热量 = TDEE − 当日缺口 + 已完成训练消耗 × 0.45，且不低于安全下限
  - 当日缺口 = 方案缺口 + 策略的训练日 / 休息日增量；BMI < 18.5 时取消缺口
  - 状态自适应：生理期缺口不超过 100，疲惫不超过 150
  - 蛋白质：增肌 1.8 g/kg，BMI ≥ 28 时 1.45 g/kg，其余 1.65 g/kg；碳水按训练日 / 休息日占比
  - 四餐预算：早餐 28% / 午餐 37% / 晚餐 25% / 加餐 10%（`MEAL_SLOTS`）
- [ ] 自定义方案安全校验 `validateCustomPlan`，共 9 项：
  - 红色拦截：偏瘦（BMI < 18.5）禁止减脂；休息日热量低于安全下限；目标周降过快（极端时为红色，否则黄色）；每周 7 天无休息日；膝盖不适或 BMI ≥ 28 时禁止 HIIT 跳跃
  - 黄色提醒：碳水循环至少需要 3 个训练日；每周训练少于 2 天；同部位大肌群连续两天训练；单次时长偏长
  - 存在红色项时不允许启用方案
- [ ] 用户当前方案：启用、切换、结束；记录开始日期，计算当前是第几周
- [ ] 一周餐单 `buildWeekMealsForPlan`：按方案和三餐模板 `DAILY_MEAL_TEMPLATES` 生成 7 天不重样的餐单
- [ ] 一周备餐清单 `calcWeeklyPrepSummary`：汇总 7 天的采购量
- [ ] 领域测试：用林晚、陈浩、苏禾三个示例人设（`PERSONA_PRESETS`）核对每日目标和校验结果，数值与原型一致

**接口与页面**
- [ ] 接口：方案库列表、方案详情、校验自定义方案、启用方案、今日目标、一周餐单、备餐清单
- [ ] 「方案」页：方案库、方案详情、自定义方案编辑器与校验结果、执行中的方案（当前周）、备餐清单
- [ ] 「今日」页：今日热量与三大营养素目标、四餐预算、今日训练、状态切换（正常 / 疲惫 / 生理期）

## P1 训练 training

- [ ] 动作库 `WORKOUT_LIBRARY` 通过迁移导入：上肢力量、下肢臀腿、核心紧致、中速有氧、护膝有氧、HIIT燃脂、拉伸恢复、完全休息；每类包含动作、组数、次数或时长、组间休息、目标肌群、时长与消耗
- [ ] 按伤病替换：膝盖不适或大基数时用「护膝有氧」替换 HIIT
- [ ] 腰椎敏感：原型里只有档案字段、没有对应规则，先补产品规则（规避哪些动作、用什么替换）再实现
- [ ] 训练打卡：完成后计入当日额外消耗，参与每日目标计算
- [ ] 跟练页面（原型 `openWorkoutPlayer`）：按动作计时、组间休息倒计时

## P2 饮食记录 nutrition

- [ ] 饮食记录：按餐次添加、删除食材并调整克重（原型 `openAddFoodModal`），复制某一天的餐单（`openCopyDayModal`）
- [ ] 份量营养 `calcItemMacros`：复用领域层已有的 `Food.nutritionFor`
- [ ] 饮食评分 `evaluateDiet`：满分 100，其中热量 30、蛋白 25、碳脂 20、纤维 15、洁净 10；等级 S ≥ 90、A ≥ 80、B ≥ 68、C ≥ 52；并给出提醒
- [ ] 等值换菜 `findSmartSwaps`：在同一换菜分组内按热量等值换算克重
- [ ] 放纵餐补救 `calcCheatMealRescue`：超出热量折算、未来两天的温和微调和餐后快走时长
- [ ] 外食指南 `EATING_OUT_GUIDE`、餐食灵感 `MEAL_INSPIRATIONS`：作为参考数据入库并展示
- [ ] 饮水打卡：按饮水目标记录杯数

## P2 身体 body

- [ ] 体重记录：按日期记录，档案里的当前体重与最新记录保持一致（原型 `openWeightModal`）
- [ ] 体重趋势折线图
- [ ] 睡眠时长记录
- [ ] 周身体报告 `generateBodyReport`：五维雷达（7日饮食、蛋白质量、训练履约、睡眠饮水、体态趋势）与连续打卡天数

## P3 上线准备

- [ ] 生产后端使用 HTTPS 域名，在小程序后台配置 request 合法域名，替换 `frontend/.env.production`
- [ ] 食材图片迁到 CDN 或对象存储，主包保持在 2 MB 以内
- [ ] 小程序隐私保护指引与隐私授权（涉及身高、体重、伤病等身体数据）
- [ ] 账号注销与个人数据删除
- [ ] 确认服务类目与审核材料（健身 / 健康类）
- [ ] 生产配置：关闭 springdoc（`/v3/api-docs`、`/swagger-ui.html`），确认日志级别与 Actuator 暴露范围
- [ ] 登录接口限流，异常监控与告警
- [ ] 部署方案：镜像构建、数据库备份、生产环境 Flyway 的执行方式

## 已知问题与技术债

- [ ] npm 新版默认跳过安装脚本（esbuild、vue-demi、core-js、core-js-pure）：目前构建正常，确认后用 `npm install-scripts approve` 显式放行，或在 AGENTS.md 记录为不需要
- [ ] Flyway 提示本机 MySQL 26.10 高于其验证过的版本（9.4）：确定生产 MySQL 版本后复核
- [ ] Lettuce 在 macOS 上提示缺少 `netty-resolver-dns-native-macos`：只影响本机 DNS 解析，评估是否在 dev 环境引入
- [ ] 会话 7 天固定过期、不续期：小程序端靠 401 自动重新登录，评估是否需要滑动续期

## 已完成

- [x] 后端 DDD 五模块骨架：MyBatis-Flex、Flyway、Redis、MapStruct；Spotless、Checkstyle、ArchUnit 在构建中强制执行
- [x] identity：微信登录（dev 登录桩）、Redis 会话、登出
- [x] body：身体档案保存与读取；BMI、BMR、TDEE、安全热量下限、理想体重、腰臀比、饮水目标（原型 `calcBaseMetabolism`）
- [x] nutrition：食材库 35 种（`FOOD_DB`）按分类查询，带推荐单份营养
- [x] 前端 uni-app 骨架：四个 Tab、请求封装（自动登录、401 重试）、设计令牌与底部导航图标
- [x] AGENTS.md、CLAUDE.md、java-style 技能、原型源码归档
- [x] 初始化 git 仓库并完成第一次提交
