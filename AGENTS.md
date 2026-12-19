# AGENTS.md — 轻塑 FitCraft

「轻塑 FitCraft」是练 + 吃一体化的减脂健身微信小程序。本文件是项目的**唯一规则来源**，人和各类编码代理（Claude Code、Codex 等）都按它工作。代理专属的用法写在各自的入口文件（如 `CLAUDE.md`），不在那里重复本文件的内容。

## 0. 规则优先级

1. **本文件的项目约定**优先于通用规范。冲突时以本文件为准。
2. **Java 代码**一律遵守 `.agents/skills/java-style/SKILL.md`（Google Java Style + 工程质量），需要时读 `references/` 下的细节。写、改、评审 Java（含测试）前先读，交付前过完它的 §18 自查清单。§12 中关于 `java.util.Date` 的兼容条款不适用本项目（见 §11）。
3. **业务规则**以后端领域模型和领域测试为准；`docs/prototype/` 是交互原型，用来理解需求，不直接照搬实现（见 `docs/prototype/README.md`）。原型受 JS 二进制浮点误差影响的取整结果（如 `(5.05).toFixed(1)` 得 5.0）不作为依据，以后端 `BigDecimal` + `HALF_UP` 的结果为准，在对应领域测试里注明差异即可。
4. 修改规范时：项目约定改本文件；通用 Java 规范只改 `.agents/skills/java-style/` 下的正文。

## 1. 技术栈

| 层面 | 选型 | 版本 |
|---|---|---|
| 语言 / 运行时 | Java（虚拟线程已开启） | JDK 25 |
| 框架 | Spring Boot（Spring Framework 7、Jackson 3） | 4.2.0 |
| ORM | MyBatis-Flex（`mybatis-flex-spring-boot4-starter` + APT 生成 TableDef） | 1.11.8 |
| 关系库 / 迁移 | MySQL + Flyway | MySQL 8.4+，Flyway 11 |
| 会话 | MySQL `user_session` 表（不使用 Redis，见 §7） | — |
| 对象转换 | MapStruct（+ `lombok-mapstruct-binding`） | 1.6.3 |
| 样板代码 | Lombok（只在编译期） | Boot 托管 |
| 接口文档 | springdoc-openapi，`/swagger-ui.html` | 3.x |
| 测试 | JUnit 6、AssertJ、Mockito、ArchUnit | Boot 托管 / 1.5 |
| 机检 | Checkstyle 14、Spotless + google-java-format | 见 `backend/pom.xml` |
| 前端 | uni-app（Vue 3 + TypeScript + Vite）+ Pinia，目标平台微信小程序，H5 用于本地调试 | 见 `frontend/package.json` |

升级任何一项的大版本前先在本文件记录原因和影响面。

## 2. 仓库结构

```
backend/                     Maven 多模块（groupId com.fitcraft）
  fitcraft-domain/           领域层：聚合、值对象、领域服务、仓储接口、错误码（不依赖任何框架）
  fitcraft-application/      应用层：用例编排、Cmd / Query / Vo、Assembler、端口接口
  fitcraft-infrastructure/   基础设施层：MyBatis-Flex 持久化（含会话存储）、微信网关、Flyway 迁移脚本
  fitcraft-interfaces/       接口层：REST Controller、鉴权拦截器、统一响应与异常处理
  fitcraft-bootstrap/        启动装配：Spring Boot 主类、配置文件、领域服务 Bean、架构测试
  config/checkstyle/         Checkstyle 规则
frontend/                    uni-app 小程序
docs/prototype/              交互原型源码（业务规则参考，不参与构建）
docs/plans/                  功能实现方案（实现前的设计草稿；进度记在 TODO.md，落地后以代码、领域测试和本文件为准）
.agents/skills/java-style/   Java 规范正文（各代理共用）
```

## 3. 后端分层（DDD）

### 3.1 依赖方向

```
interfaces ──> application ──> domain <── infrastructure
      └──────────── bootstrap 装配全部 ────────────┘
```

- 依赖方向由 Maven 模块依赖保证，再由 `fitcraft-bootstrap` 的 `ArchitectureTest`（ArchUnit）兜底：分层依赖、领域层不依赖框架、应用层不依赖 Web/持久化、接口层不直接访问仓储、`XxxRow` 不出基础设施层、Controller 必须按 Cmd/Query 拆分且放在 `interfaces.web.<上下文>`、`XxxRepositoryImpl` 只在基础设施层、所有类都在下表允许的包里。
- 新增的分层约束**写进 `ArchitectureTest`**，不要只写在文档里。
- 包按「层 → 限界上下文」组织：`com.fitcraft.<layer>.<context>`，如 `com.fitcraft.domain.body`、`com.fitcraft.infrastructure.persistence.body`。各层的上下文包同名（`identity`、`body`、`report`、`nutrition`、`training`、`plan`），跨上下文共享的放各层的 `shared`。层的根包不直接放类，上下文包下不再分子包。

| 模块 | 允许的包 | 放什么 |
|---|---|---|
| domain | `domain.<上下文>`、`domain.shared` | 聚合、值对象、领域服务、仓储接口、错误码；`shared` 放 `BusinessException`、`ErrorCode`、`DecimalRange` |
| application | `application.<上下文>` | 应用服务、Cmd / Query / Vo、Assembler、出站端口（如 `identity.SessionStore`） |
| infrastructure | `infrastructure.persistence.<上下文>`、`infrastructure.persistence.shared`、`infrastructure.wechat` | 先按技术、再按上下文分：Row / Mapper / RowConverter / RepositoryImpl 与会话存储 `MySqlSessionStore` 放 `persistence.<上下文>`（APT 生成的 TableDef 在其下的 `table` 子包），`PersistenceConfig`、`DelimitedColumns` 放 `persistence.shared`，微信客户端放 `wechat` |
| interfaces | `interfaces.web.<上下文>`、`interfaces.web.shared`、`interfaces.web.auth` | Controller 放 `web.<上下文>`；`Result`、`GlobalExceptionHandler`、Web 与 OpenAPI 配置放 `web.shared`；全局鉴权机制（拦截器、`@CurrentUser`、`@PublicApi`）放 `web.auth` |
| bootstrap | `com.fitcraft`（只放 `FitCraftApplication`）、`bootstrap.config` | 主类留在根包以扫描全部模块；`ClockConfig`、`DomainServiceConfig` 放 `bootstrap.config` |

- 新增上下文或包时，同步上表和 `ArchitectureTest` 的 `CONTEXTS` / `PACKAGE_LAYOUT`；测试类与被测类同包。

### 3.2 命名体系

| 后缀 / 形态 | 所在层 | 用途与写法 |
|---|---|---|
| 无后缀（如 `BodyProfile`、`Food`） | domain | 聚合根 / 实体：`@Getter` + `@Builder` + `@AllArgsConstructor(access = PRIVATE)`，**没有 setter**；状态变化走表达意图的方法（`create`、`update`、`recordLogin`） |
| record（如 `BodyMeasurement`） | domain | 值对象：不可变，紧凑构造器里校验不变量、统一精度 |
| `XxxCalculator` 等 | domain | 无状态领域服务：`final class`，在 `bootstrap` 的 `DomainServiceConfig` 里声明为 `@Bean` |
| `XxxRepository` | domain | 仓储接口，按聚合定义，入参出参都是领域对象 |
| `XxxErrorCode` | domain | 每个上下文一个错误码枚举，实现 `ErrorCode` |
| `XxxCmd` | application | 写操作入参：`@Data @Builder @NoArgsConstructor @AllArgsConstructor`，只做存在性校验（见 §9） |
| `XxxQuery` | application | 查询条件超过 2 个参数时封装 |
| `XxxVo` | application | 出参：record，只含展示需要的字段，枚举可附带 `xxxLabel` |
| `XxxAssembler` | application | MapStruct：Cmd → 领域值对象、领域对象 → Vo |
| `XxxAppService` | application | 用例编排：写用例和与之紧密相关的读 |
| `XxxQueryService` | application | 纯读用例 |
| `XxxGateway` / `XxxStore` | application | 出站端口（微信、会话存储等），由基础设施层实现 |
| `XxxRow` | infrastructure | 表映射对象：`@Data` + `@Table`，只在基础设施层出现 |
| `XxxMapper` | infrastructure | `@Mapper`，继承 `BaseMapper<XxxRow>` |
| `XxxRowConverter` | infrastructure | MapStruct：Row ↔ 领域对象 |
| `XxxRepositoryImpl` | infrastructure | 仓储实现 |
| `XxxClient` | infrastructure | 外部系统客户端，实现 `XxxGateway` |
| `XxxProperties` | infrastructure | record + `@ConfigurationProperties("fitcraft.xxx")`，字段带默认值 |
| `XxxCmdController` / `XxxQueryController` | interfaces | 写接口 / 读接口分开 |

### 3.3 一次请求的数据流

```
Controller（@Valid Cmd、@CurrentUser userId）
  → AppService（Assembler 把 Cmd 转成值对象；调用聚合的意图方法；控制事务）
    → 领域对象（校验不变量、计算）
    → XxxRepository（接口）→ XxxRepositoryImpl → RowConverter → Mapper
  ← 领域对象 → Assembler → Vo
← Result.success(vo)
```

### 3.4 各层规则

**领域层**
- 只允许依赖 JDK 和编译期的 Lombok；不出现 Spring、MyBatis、Jackson、Jakarta 注解。
- 不变量在构造器或工厂方法里校验，违反时抛 `BusinessException(XxxErrorCode, 用户可读的提示)`；取值范围用 `DecimalRange.check`，提示语带字段名和合理范围。
- 金额、体重、营养等小数一律 `BigDecimal`，用字符串构造（`new BigDecimal("1.375")`），舍入方式显式写 `RoundingMode.HALF_UP`；需要落库的值在值对象里按列精度统一（参考 `MeasurementPrecision`），保证接口返回值与之后读库的值一致。
- 不在领域层取当前时间：时间作为参数传入（`Year`、`Instant`），由应用层从注入的 `Clock` 取得。
- 计算规则只在领域层实现一次。派生值（如推荐单份营养 `Food.defaultPortionNutrition()`）由领域方法给出，Assembler 只负责搬运。

**应用层**
- 写用例方法加 `@Transactional(rollbackFor = Exception.class)`；只读方法不加事务。
- **事务内不做远程调用**：先完成微信 `code2session` 等外部调用，再进入事务写库（参考 `AuthAppService.loginByWeChat`）。
- 依赖外部系统时先在本层定义端口接口，基础设施层实现；应用层不出现 HTTP、SQL 等技术类型。
- 需要当前时间时注入 `java.time.Clock`。

**接口层**
- Controller 只做参数接收、`@Valid` 校验、调用应用服务、包装 `Result`，不写业务分支。
- 路径格式 `/api/v1/<上下文>/<资源>`；查询用 GET，幂等的整体保存用 PUT，动作或新建用 POST。
- 默认所有 `/api/**` 都需要登录；匿名接口在方法上加 `@PublicApi`。
- 当前用户只能通过 `@CurrentUser Long userId` 取得，**不得从请求体、路径或查询参数接收 userId**。

**基础设施层**：持久化见 §6，会话见 §7，外部系统客户端设置连接与读取超时，失败时记 warn 日志并抛对应上下文的业务异常。

## 4. 接口契约

- 统一响应 `Result<T>{code, msg, data}`。业务成功与失败都返回 **HTTP 200**，以 `code` 区分；只有不存在的路由返回 HTTP 404。
- 通用结果码（`CommonErrorCode`）：

| code | 含义 |
|---|---|
| 200 | 成功 |
| 400 | 参数不合法（校验失败、类型不匹配、请求体无法解析） |
| 401 | 未登录或会话已失效（前端据此重新登录） |
| 403 | 无权限 |
| 404 | 数据不存在 |
| 500 | 系统异常（不向用户透出细节） |
| 1000 | 通用业务失败 |

- 业务错误码按上下文分段，每个上下文一个枚举，码值在段内唯一，**发布后不改含义**：

| 段 | 上下文 | 枚举 |
|---|---|---|
| 2xxx | 身份与登录 identity | `IdentityErrorCode` |
| 3xxx | 身体档案 body | `BodyErrorCode`（3001 未建档：前端引导去建档；3004 体重记录日期不在今天及之前 60 天内） |
| 4xxx | 饮食营养 nutrition | `NutritionErrorCode`（4001 只能调整本周的餐单；4002 食材不存在，别人的自定义食材也按不存在处理；4003 餐单数据超出范围（克重、份数）；4004 该提醒没有可一键补充的食材；4006 自定义食材数据超出范围；4007 自定义食材数量已达上限；4008 自定义食材重名） |
| 5xxx | 训练 training | `TrainingErrorCode`（5001 训练课程不存在） |
| 6xxx | 减脂方案 plan | `PlanErrorCode`（6002 未通过安全把关：提示语列出全部红色拦截项；6003 未启用方案：前端引导去选方案；6005 打卡数据超出合理范围） |

- 提示语面向用户，用中文写清楚原因和可以怎么改（如“体重(kg)须在 30~250 之间，当前为 20”）；不包含内部 id、表名、堆栈。
- 异常统一由 `GlobalExceptionHandler` 转换：业务异常记 warn，系统异常记 error 并带堆栈。不要在 Controller 里 try/catch 转 `Result`。
- 接口字段改名、删字段、改枚举值属于不兼容变更：同步修改 `frontend/src/api/types.ts`，并在提交说明里写明。

## 5. 安全

- 微信 AppSecret 只通过环境变量 `FITCRAFT_WECHAT_APP_SECRET` 注入，**不写进任何提交的文件**；数据库口令同理（`FITCRAFT_DB_*`）。
- 微信返回的 `session_key` 不映射、不存储、不打印、不返回给前端。
- 会话令牌：32 字节 `SecureRandom`，base64url；库里（`user_session.token_hash`）只存令牌的 SHA-256；令牌不进日志、不放 URL。
- 登录桩 `StubWeChatAuthGateway` 只在 `dev` profile 且 `fitcraft.wechat.stub-enabled=true` 时生效，其它环境不得开启。
- 日志不记录令牌、openId 全文、手机号等个人标识；需要定位用户时记 userId。
- 前端只把令牌存在本机 storage，不写日志。

## 6. 持久化（MySQL + MyBatis-Flex + Flyway）

**表结构**
- 迁移脚本放在 `fitcraft-infrastructure/src/main/resources/db/migration`，命名 `V{序号}__{说明}.sql`。**已在任何共享环境执行过的迁移不得修改**，改结构就新增一个版本；只在本机执行过的可以改，改完删掉本地库重建。
- 表名、列名 snake_case，表名单数；主键 `id BIGINT AUTO_INCREMENT`。
- 每张表都有 `created_at` / `updated_at`（`DATETIME(3)`，由库默认值和 `ON UPDATE` 维护），Row 里不映射。
- 字符集 `utf8mb4`，排序规则 `utf8mb4_0900_ai_ci`；每列都写 `COMMENT`。
- 不建外键，一致性由领域层保证；唯一键前缀 `uk_`，普通索引前缀 `idx_`。
- 枚举存枚举名（`VARCHAR`），不存序号；布尔用 `BOOLEAN`；小数用 `DECIMAL`，精度与领域层统一的精度一致；时刻存 `DATETIME(3)`，Java 侧用 `Instant`。
- 小而封闭、不参与查询的多值集合（如伤病）可以存逗号分隔的 `VARCHAR`，编解码统一用 `DelimitedColumns`。
- 参考数据（系统食材、内置方案、餐单模板等）通过版本化迁移写入（如 `V2__seed_food_catalog.sql`），不在代码里硬编码。用户自定义食材与系统食材同表，以 `owner_user_id` 区分（系统食材为空），只有本人可见。
- 领域规则按取值分支的封闭集合（如饮食策略、训练类型、方案目标、身体状态）连同其规则参数定义为领域层枚举，不入库；表里只存枚举名。改这类参数属于改业务规则，先改领域测试。
- 时区：JDBC URL 使用 `connectionTimeZone=%2B08:00&forceConnectionTimeZoneToSession=true`。用固定偏移而不用 `Asia/Shanghai`，因为 MySQL 未导入时区表时无法识别时区名；中国不实行夏令时，两者等价。

**MyBatis-Flex**
- Mapper 加 `@Mapper` 并继承 `BaseMapper<XxxRow>`，由 `PersistenceConfig` 统一扫描。
- 条件查询用 `QueryWrapper` + APT 生成的 TableDef（`FOOD_ROW.CATEGORY.eq(...)`），不手写列名字符串；只有复杂统计 SQL 才写 XML。
- 新增用 `insertSelective`（让库默认值生效）；保存聚合用 `update(row, false)`，即不忽略 null，整体覆盖，这样用户清空的可选字段会真正清空。
- 仓储的 `save` 返回持久化后的领域对象（带 id）。
- 禁止循环里查库（N+1），先批量查询再在内存里组装。

## 7. 会话存储

- 登录会话存在 MySQL `user_session` 表，由 `MySqlSessionStore` 实现应用层端口 `SessionStore`。
- 不使用 Redis：会话曾是 Redis 的唯一用途，而微信云托管不提供 Redis，单独购买并对接 VPC 的成本与运维不值得（2026-12 改存 MySQL，迁移 `V15__user_session.sql`）。
- 表里只存令牌的 SHA-256 摘要（唯一键）和过期时刻，有效期取 `fitcraft.session.ttl`（默认 7 天）。过期判定写在查询条件里（`expires_at > 当前时刻`），不依赖定时任务；用户再次登录时删除其名下已过期的会话。
- 没有测量到性能问题前不给数据库查询加缓存。将来确需 Redis（多实例共享缓存、限流计数等）时，先在本节记录原因和影响面；会话只需替换 `SessionStore` 的实现。

## 8. MapStruct

- 全局编译参数（`backend/pom.xml`）：`defaultComponentModel=spring`、`defaultInjectionStrategy=constructor`、`unmappedTargetPolicy=ERROR`。目标字段漏映射会编译失败，需要忽略时显式写 `@Mapping(target = "x", ignore = true)` 并说明原因。
- `XxxAssembler` 在应用层，`XxxRowConverter` 在基础设施层；转换器里不写业务逻辑。
- 已知问题：record 上“单参数、返回同类型”的方法（如 `NutritionFacts.forGrams`、`Macronutrients.scale`）会被 MapStruct 当成 fluent setter，目标是这类值对象时改用手写的 `default` 方法构造（参考 `FoodRowConverter.toNutrition`）。
- 单元测试里直接 `new XxxAssemblerImpl()`，不启动 Spring。

## 9. 校验分工

- `XxxCmd` 上只用 `@NotNull` / `@NotBlank` 等存在性与格式校验。
- 取值范围、跨字段规则、业务规则全部在领域层校验，作为唯一来源，提示语在那里写好。
- 前端只做必填和数字格式检查，范围以后端返回的提示为准，避免两端规则不一致。

## 10. Java 25 语言特性（覆盖通用规范中按 Java 8 写的条款）

- 值对象、Vo、配置属性、外部接口响应用 `record`；Cmd 沿用 §3.2 的 Lombok 写法。
- 封闭的取值集合用 `enum`；封闭的类型层级用 `sealed interface` + `record`。
- 对封闭集合的分支处理用 `switch` 表达式（编译器检查穷尽性），不写 `default`，这样新增枚举值或子类型时编译报错、不会被静默兜住；`switch` 语句仍按 Checkstyle 要求写 `default`。
- 可以使用 `instanceof` 模式匹配、文本块。
- `var` 只用于右侧已明确写出类型的局部变量（如 `var list = new ArrayList<Food>()`）。
- 已开启虚拟线程（`spring.threads.virtual.enabled=true`）：不在请求链路上使用 `ThreadLocal` 传递上下文，用请求属性或方法参数。

## 11. 时间

- 只用 `java.time`，不使用 `java.util.Date`、`Calendar`、`SimpleDateFormat`。
- 业务时区 `Asia/Shanghai`，由 `bootstrap` 的 `ClockConfig` 提供 `Clock`；代码里不直接调用无参的 `now()`。
- 时刻用 `Instant`，日期用 `LocalDate`，年份用 `Year`。

## 12. 测试

- 单元测试不启动 Spring 容器：领域层用纯 JUnit；应用层用 Mockito mock 仓储和端口，Assembler 直接 new，`Clock` 用固定时钟；接口层用 `MockHttpServletRequest` 等测试替身。
- 命名 `方法_场景_预期`，结构 AAA，一个测试只验证一个行为；每个测试方法有一句 Javadoc 说明业务意图。
- 新增或修改领域规则必须先补领域测试；计算类规则用原型中的示例人设（林晚、陈浩等）给出可核对的数值。
- `mvn verify` 不得依赖本机 MySQL 或网络。需要真实中间件的集成测试后续用 Testcontainers 单独接入，并在这里补充运行方式。
- `ArchitectureTest` 必须保持全绿。

## 13. 构建与机检

在 `backend/` 下执行：

```bash
mvn spotless:apply   # 按 google-java-format 格式化
mvn verify           # 编译 + Spotless 检查 + Checkstyle + 单元测试 + 架构测试
```

- `validate` 阶段执行 `spotless:check` 和 `checkstyle:check`（含测试代码），**任何违规都会让构建失败**；仓库没有存量豁免，新代码保持零违规。
- Checkstyle 规则在 `backend/config/checkstyle/checkstyle.xml`，与 java-style 技能 §19 的口径一致：方法 ≤ 80 行、圈复杂度 ≤ 15、if/for 嵌套 ≤ 3 层、参数 ≤ 5 个、文件 ≤ 1000 行、所有类型/方法/字段都要有 Javadoc、`@author`/`@since` 格式、禁止通配符 import、`System.out`、`printStackTrace`、`parallelStream`、`SimpleDateFormat`。
- 类注释的 `@since` 写文件的实际创建时间，格式 `yyyy/MM/dd HH:mm:ss.`。
- 本地启动：先 `mvn install -DskipTests`，再 `mvn -pl fitcraft-bootstrap spring-boot:run -Dspring-boot.run.profiles=dev`；或直接运行 `java -jar fitcraft-bootstrap/target/fitcraft.jar --spring.profiles.active=dev`。`dev` profile 连本机 MySQL，并开启登录桩；未指定 profile 时所有连接信息都必须来自环境变量。
- 接口文档：启动后访问 `/swagger-ui.html`。

## 14. 前端约定（`frontend/`）

- 结构：`src/api`（`http.ts` 请求封装、`types.ts` 接口类型、按上下文分文件的接口函数）、`src/stores`（Pinia）、`src/components`（跨页面复用的通用组件：`ScaleRuler` 刻度尺、`BottomSheet` 底部弹层、`ProgressRing` 环形进度、`AppIcon` 图标；只做交互和展示，不做业务换算）、`src/pages/<tab>/index.vue`（Tab 页）、`src/subpackages/<上下文>/<页面>/index.vue`（分包页面）、`src/constants`（枚举文案、`routes.ts` 页面路由、`icons.ts` 图标路径、`palette.ts` 色值）、`src/utils`、`src/static`。
- 分包：Tab 页必须在主包 `pages/`，其余页面按限界上下文放进 `subpackages/<上下文>/`（与后端上下文同名，如 `training`、`nutrition`、`report`），在 `pages.json` 的 `subPackages` 声明，并用 `preloadRule` 在入口 Tab 页预下载；`manifest.json` 开启 `mp-weixin.optimization.subPackages`，只被分包引用的代码随分包打包。页面跳转引用 `constants/routes.ts` 的常量，不手写路径；新增页面时同步 `pages.json` 与 `routes.ts`。
- 页面不直接调用 `uni.request` 或 `wx.cloud.callContainer`，一律走 `api/http.ts` 的 `request<T>`：它负责选择传输方式、附加 Bearer 令牌、拆开 `Result`、没有令牌时先登录、遇到 401 重新登录并重试一次，失败抛 `ApiError(code, message)`。GET 遇到网络失败重试一次，写请求不重试；登录遇到网络失败用新的 `wx.login` code 重试一次（code 只能用一次）。
- 传输方式：小程序端配置了 `VITE_CLOUDRUN_ENV` 与 `VITE_CLOUDRUN_SERVICE` 时经 `wx.cloud.callContainer` 访问微信云托管（微信内网链路，无需配置服务器域名，超时上限 15 秒，要求基础库 ≥ 2.23.0），否则用 `uni.request`；H5 始终用相对路径。
- `types.ts` 与后端 Vo / Cmd 一一对应；后端结果码用具名常量（如 `BodyErrorCode.PROFILE_NOT_FOUND`），不写裸数字。
- **前端不做业务计算**：代谢指标、份量营养、方案安全校验等都由后端领域层算好下发，前端只负责展示和交互。
- 样式：设计令牌是 `App.vue` 里 `page` 上的 CSS 变量，页面样式只引用变量；尺寸用 `rpx`；页面样式加 `scoped`。图标和 canvas 读不到 CSS 变量，色值取 `constants/palette.ts`（与令牌同值，改色时两处同步）；图标用 `AppIcon`（SVG 转 base64 后交给 `<image>`），不引入图标字体或组件库。
- 交互：每页一个主区块，说明文字能省则省，细节与二级操作收进 `BottomSheet`；空状态给出下一步按钮；页面首次加载失败时显示重试，不留空白。输入框加 `placeholder-class="input-ph"`（小程序只认全局类）。
- 平台差异用 uni-app 条件编译（`// #ifdef MP-WEIXIN`），不在运行时判断平台。
- 小程序主包与单个分包各不超过 2 MB：主包只放 Tab 页、共享代码和 Tab 页用到的静态资源；只被分包页面用到的图片放进该分包目录；食材图片上线前迁到 CDN。
- 环境变量：`VITE_CLOUDRUN_ENV` / `VITE_CLOUDRUN_SERVICE`（云托管环境 ID 与服务名，生产构建使用）、`VITE_API_BASE_URL`（不走云托管时的后端地址，H5 开发经 Vite 代理转发；小程序直连时必须是小程序后台配置的 HTTPS 合法域名）、`VITE_DEV_LOGIN_CODE`（H5 开发登录用，只对后端登录桩有效）。开发期要让小程序连云托管，把前两项写进不提交的 `.env.development.local`。
- 命令：`npm run dev:h5`（浏览器调试）、`npm run dev:mp-weixin`（产物在 `dist/dev/mp-weixin`，用微信开发者工具导入）、`npm run build:mp-weixin`、`npm run type-check`。小程序 AppID 填在 `src/manifest.json` 的 `mp-weixin.appid`。

## 15. 限界上下文与原型规则

各上下文对应的原型规则如下。**进度和具体待办只记在 [TODO.md](TODO.md)**，这里不写状态，避免两处不一致。

| 上下文 | 原型中的规则与数据 |
|---|---|
| identity 身份 | — |
| body 身体档案 | `calcBaseMetabolism`、体重记录（`openWeightModal`） |
| report 身体报告 | `generateBodyReport`：汇总 body、nutrition、plan 的数据评分，只读、不定义错误码（沿用 3001、6003），其它上下文不依赖它 |
| nutrition 饮食 | `FOOD_DB`、`calcItemMacros`、`evaluateDiet`、`findSmartSwaps`、`calcCheatMealRescue`、`EATING_OUT_GUIDE`、`MEAL_INSPIRATIONS` |
| training 训练 | `WORKOUT_LIBRARY`，按伤病替换动作（原型只有膝关节规则；腰椎等其余替代动作按通用健身安全做法补充，必须附带系统局限与就医建议） |
| plan 减脂方案 | `DIET_STRATEGIES`、`BUILTIN_PLANS`、`calcDayTargets`、`validateCustomPlan`（9 项检查）、`buildWeekMealsForPlan`、`calcWeeklyPrepSummary` |

新增一个上下文的落地顺序：领域模型与领域测试 → 仓储接口 → 迁移脚本 → Row / Mapper / RowConverter / RepositoryImpl → Cmd / Vo / Assembler / AppService 与测试 → Controller → 错误码 → 前端 `types.ts`、接口函数与页面 → `mvn verify` 与 `npm run type-check`。

## 16. 交付检查清单

- [ ] 分层与命名符合 §3，`ArchitectureTest` 通过。
- [ ] Java 代码过完 java-style §18 自查清单。
- [ ] `mvn verify` 通过（Spotless、Checkstyle、单元测试、架构测试）。
- [ ] 改了前端时 `npm run type-check` 通过，并在 H5 或微信开发者工具里实际操作过改动的页面。
- [ ] 表结构变更通过新增 Flyway 版本完成，没有修改共享环境已执行的迁移。
- [ ] 接口有不兼容变更时，前端 `types.ts` 已同步。
- [ ] 没有提交口令、AppSecret、令牌；日志里没有令牌和个人标识。
- [ ] `TODO.md` 已同步：完成的项已勾选，新发现的待办已补充。
- [ ] 交付说明如实写明执行了哪些检查，没执行的写“未执行”。
