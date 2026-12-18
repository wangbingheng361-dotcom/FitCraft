# 拍照识别食材营养：实现方案

> 状态：方案草稿，尚未开始实现（2026-12-17）。
> 进度只记在 [TODO.md](../../TODO.md)「P2 饮食记录 nutrition」。规则仍以 [AGENTS.md](../../AGENTS.md) 为准。落地后以代码和领域测试为准，本文不再逐项同步。

## 1. 目标与范围

| 阶段 | 做什么 | 结果去哪 |
|---|---|---|
| 一期 | 拍包装上的**营养成分表**，识别出每 100g 的营养成分 | 预填「新建食材」表单，用户核对后保存为自定义食材 |
| 二期 | 拍**菜品照片**，识别候选食材和估计克重 | 用户选定并调整克重后，加入当天餐单 |

明确不做：

- **自动保存**：识别结果只是草稿，必须由用户点保存。
- **保存照片**：照片只用于这一次识别，不写库、不写日志、不长期存储。
- **条形码查库**：国内没有免费又可靠的包装食品营养数据库，第三方接口的数据质量参差不齐。

## 2. 为什么一期只做营养成分表

预包装食品按国标必须标示营养成分表，强制项目正好覆盖 `SaveCustomFoodCmd` 的必填营养字段：

| 成分表上的行 | 表单字段 | 说明 |
|---|---|---|
| 能量（kJ，也可能同时标 kcal） | `energy` + `energyUnit` | 沿用现有 `EnergyUnit.KJ` 的换算（÷4.184），不另写一套 |
| 蛋白质 | `proteinG` | |
| 脂肪 | `fatG` | |
| 碳水化合物 | `carbsG` | |
| 钠 | `sodiumMg` | |
| 膳食纤维（可选标示） | `fiberG`（选填） | 没标就留空 |
| 饱和脂肪、糖（新国标新增） | 暂无字段 | 识别出来只展示、不入库，见 §13 |
| — | `name` | 成分表上通常没有品名，照片里能看到品名时给出建议，否则由用户填写 |
| — | `swapGroup`、`glycemicIndex`、`handPortion` | 成分表上没有，仍由用户选择 |
| 「每份 xx g」 | `defaultGrams` | 成分表按每份标示时，把每份克重作为推荐单份的建议值 |

- 现行 GB 28050-2011 强制标示"1+4"：能量和蛋白质、脂肪、碳水化合物、钠。
- GB 28050-2025 于 2025-03-27 发布，2027-03-16 起实施，改为"1+6"，新增饱和脂肪和糖。过渡期内货架上两种标签并存，识别要同时兼容。
- 识别的是印在包装上的数字，用户可以对照包装逐项核对，可信度高。
- 菜品照片要同时猜"是什么"和"有多少克"，克重误差很大，不适合用来生成食材数据，所以放到二期，且只作为加餐单的估算（§11）。

## 3. 用户流程

1. 用户在「新建食材」页（`subpackages/nutrition/food-edit`）顶部点「拍营养成分表」。一期只在新建时提供，修改食材时不提供。
2. 用户用相机拍照或从相册选图，前端把长边压缩到约 1280px。
3. 上传识别，显示"识别中…"，一般几秒，最长约 10 秒。
4. 识别结果回填表单：
   - 识别出的字段标出"请核对"。
   - 顶部说明换算方式，如"已按每份 30g 换算为每 100g""已按每 100mL ≈ 100g 近似"。
   - 能量自洽检查不通过时，给出黄色提示"能量与三大营养素对不上，请重点核对"。
5. 用户补齐名称、分组、升糖速度后点保存。保存走现有的 `POST /api/v1/foods/custom`，原有校验不变（4006 超出范围、4007 数量上限、4008 重名）。
6. 识别失败时，提示原因和重拍建议，表单保持可手动填写。

## 4. 设计原则

1. **模型只读数，不计算**：只输出成分表上原样印的数值、单位和计量基准（每 100g、每 100mL 或每份）。
2. **换算和判断只在领域层**：每份换算成每 100g、mL 近似、能量自洽检查，都用 `BigDecimal` + `HALF_UP` 实现一次（AGENTS.md §3.4）。前端不做换算（§14）。
3. **识别结果只是草稿**：识别接口不写食材表，保存时仍由 `CustomFoodSpec` 做唯一的范围校验。
4. **照片用完即弃**：照片只在内存中处理。传图方式选对象存储时，识别后立即删除文件（§9）。
5. **服务商可替换**：识别服务定义为应用层端口，由基础设施层实现，换一家只改一个客户端类。

## 5. 领域层（`domain.nutrition`）

**`LabelBasis` 枚举**：计量基准，取值 `PER_100G`、`PER_100ML`、`PER_SERVING`。

**`NutritionLabelReading` record**：模型读到的原始数值，紧凑构造器只校验必填和非负。

| 字段 | 类型 | 说明 |
|---|---|---|
| `basis` | `LabelBasis` | 成分表同时有"每 100g"和"每份"两列时，取每 100g |
| `servingSize` | `BigDecimal`，可空 | 每份的 g 或 mL，`PER_SERVING` 时必填 |
| `energy` / `energyUnit` | `BigDecimal` / `EnergyUnit` | 同时标 kJ 和 kcal 时取 kJ |
| `proteinG`、`fatG`、`carbsG` | `BigDecimal` | |
| `sodiumMg` | `BigDecimal` | |
| `fiberG`、`saturatedFatG`、`sugarG` | `BigDecimal`，可空 | |
| `nameHint` | `String`，可空 | 照片里能看到的品名 |

**`toDraft()` 方法**：返回 `CustomFoodDraft` record。

- 按基准把各项缩放到每 100g，倍数为 `100 / servingSize`。
- 能量**保留标签上的单位**：基准本来就是每 100g 时，数字和包装完全一致，便于核对。kJ 到 kcal 的换算仍在保存时由 `EnergyUnit.toKcal` 完成。
- `PER_SERVING` 时，把 `servingSize` 作为 `defaultGrams` 的建议值；超出单份范围（10~1000g）时不建议。
- 附带提示列表，每条是一个 `LabelNotice` 枚举：
  - `SERVING_CONVERTED`：已从每份换算。
  - `MILLILITER_AS_GRAM`：按 1mL ≈ 1g 近似。牛奶、饮料常按每 100mL 标示，密度接近 1，误差可接受，但要提示。
  - `ENERGY_MISMATCH`：能量自洽检查未通过。
  - `NEW_LABEL_NUTRIENTS`：读到了饱和脂肪或糖，仅展示。

**能量自洽检查**：

- 按 GB 28050 的能量折算系数估算：蛋白质、碳水化合物 17 kJ/g，脂肪 37 kJ/g，膳食纤维 8 kJ/g。估算值与标示能量偏差过大时，给出 `ENERGY_MISMATCH`。
- 这项只提示、不拦截。糖醇、酒精、标签取整都会造成偏差。
- 阈值先取 20%，并且绝对差值超过约 40 kJ 才提示，再用真实样例校准。

**无法生成草稿的情况**：统一抛 4009，提示语写清楚怎么重拍。

- 照片里不是营养成分表，或者看不清。
- 按每份标示，但没读到每份的克重。

**错误码**：在 `NutritionErrorCode` 新增以下三个，同步 AGENTS.md §4 的码段说明。已有的码不变。

| 码 | 枚举 | 默认提示 |
|---|---|---|
| 4009 | `LABEL_NOT_RECOGNIZED` | 没有识别出营养成分表 |
| 4010 | `RECOGNITION_QUOTA_EXCEEDED` | 今天的识别次数已用完 |
| 4011 | `RECOGNITION_UNAVAILABLE` | 识别服务暂时不可用，请稍后再试或手动填写 |

**领域测试**：用真实成分表整理出的期望值，至少覆盖以下几类。照片本身不进仓库。

| 样例 | 覆盖点 |
|---|---|
| 燕麦片 | 每 100g，只标 kJ |
| 纯牛奶 | 每 100mL |
| 坚果小包 | 只有每份 25g |
| 无糖饮料 | 能量和各项为 0 |
| 新国标标签 | 有饱和脂肪和糖 |
| 糖醇饼干 | 触发自洽提示 |
| 进口食品英文标签 | Calories 视为 kcal |

## 6. 应用层（`application.nutrition`）

**出站端口**：

- `NutritionLabelGateway`：`Optional<NutritionLabelReading> read(LabelImage image)`。没识别出成分表时返回空。
  - `LabelImage` 是应用层的 record，包含字节和媒体类型，不出现 HTTP 类型。
- `RecognitionQuotaStore`：`boolean tryConsume(Long userId, LocalDate date, int dailyLimit)`。写法同 `SessionStore`，由持久化层实现。

**用例 `FoodLabelAppService.recognize(userId, RecognizeFoodLabelCmd)`**：

1. 用注入的 `Clock` 取业务日期，扣一次当日次数。不够时抛 4010。每次调用服务商都要计费，所以失败的识别也计次。
2. 调用 `NutritionLabelGateway`。这是远程调用，**整个方法不加 `@Transactional`**。扣次数是一条原子的条件更新，自动提交，不需要事务包住远程调用（AGENTS.md §3.4）。
3. `reading.toDraft()` 生成草稿，再由 Assembler 转成 `CustomFoodDraftVo`。

**入参和出参**：

- `RecognizeFoodLabelCmd`：只做存在性校验（§9）。内容取决于传图方式：`@NotBlank imageBase64` + `mediaType`，或者 `@NotBlank fileId`。
- `CustomFoodDraftVo` record：
  - 表单要预填的字段：能量与单位、三大营养素、纤维、钠、建议单份克重、建议名称。
  - 只展示的字段：饱和脂肪、糖。
  - 提示列表：`notices: List<LabelNoticeVo{code, message}>`。

**测试**：用 Mockito mock 网关和次数存储，Assembler 直接 new，`Clock` 固定。覆盖三种情况：次数用完时不调用网关；识别为空时返回 4009；正常时得到草稿。

## 7. 基础设施层

**新包 `infrastructure.vision`**：按"先技术、后上下文"放视觉识别客户端。

- 同步更新 AGENTS.md §3.1 的包表和 `ArchitectureTest` 的 `PACKAGE_LAYOUT`，增加 `infrastructure\.vision` 这一项。

**`XxxVisionClient` 实现 `NutritionLabelGateway`**：类名在选定服务商后确定。

- 提示词要求只抄录成分表原文数值，不推算，并用服务商的 JSON Schema 结构化输出约束返回格式。不支持 Schema 时，在客户端严格校验，不符合即视为没识别出。
- 连接超时约 2 秒，读取超时约 10 秒，服务端不重试（15 秒上限见 §9）。
- 服务商返回错误或超时时，记 warn 日志并抛 4011。

**`VisionProperties`**：record + `@ConfigurationProperties("fitcraft.vision")`，字段都带默认值。

| 配置 | 说明 |
|---|---|
| `enabled` | 总开关，便于成本失控时一键关闭 |
| `base-url`、`model` | 服务商接口地址与模型名 |
| `api-key` | 只从环境变量 `FITCRAFT_VISION_API_KEY` 注入（AGENTS.md §5） |
| `connect-timeout`、`read-timeout` | 连接与读取超时 |
| `daily-limit` | 每人每天识别次数，默认 20 |
| `stub-enabled` | 开启识别桩，只在 `dev` profile 生效 |

**`StubNutritionLabelGateway`**：只在 `dev` profile 且 `stub-enabled=true` 时生效，返回固定的燕麦片读数。写法同 `StubWeChatAuthGateway`。这样不选服务商、不花钱，也能在 H5 上把整条链路做完测完。

**次数存储**：

- 新增迁移 `V{下一个版本}__food_label_recognition_quota.sql`（V16 已用于扩充食材库），新建表 `food_label_recognition_quota`：
  - 列：`user_id`、`quota_date DATE`、`used_count INT`，以及 `created_at` / `updated_at`。
  - 唯一键 `uk_user_date`。
- Row、Mapper 和 `MySqlRecognitionQuotaStore` 放在 `persistence.nutrition`。
- 扣次数：先插入当天的行（行已存在时忽略），再执行带 `used_count < 上限` 条件的 `UPDATE`。影响行数为 1 才算扣成功，并发下也不会超限。

**测试**：客户端用 `MockRestServiceServer` 覆盖超时、非 JSON、Schema 不符、空结果四种情况，确认日志里没有图片内容和 API Key。

**日志**：只记 userId、结果状态和耗时，不记图片、base64 或识别出的全文。

## 8. 接口层（`interfaces.web.nutrition`）

- 路径：`POST /api/v1/foods/custom/label-recognitions`，与现有自定义食材接口 `/api/v1/foods/custom` 保持同一前缀。
- 放在新的 `FoodLabelCmdController`，只做 `@Valid` 校验、调用应用服务、包装 `Result<CustomFoodDraftVo>`。
- 需要登录，`userId` 只通过 `@CurrentUser` 取得。

## 9. 图片怎么传到后端（先实测再定）

| 方式 | 做法 | 优点 | 代价 |
|---|---|---|---|
| A：base64 放进 JSON | 前端压缩后读成 base64，经现有 `request<T>` 发送（小程序走 callContainer，H5 走代理） | 复用登录、401 重试和传输方式选择，无需新增接口权限；图片不落任何存储，隐私最简单 | callContainer 的请求体上限官方没有给出明确数值。开发者社区里官方人员回复过：大请求会被网关以 413 拒绝，大文件建议走对象存储 |
| B：云托管对象存储 | `wx.cloud.uploadFile` 上传后拿到 fileID 传给后端；后端经开放接口服务调用 `/tcb/batchdownloadfile` 取临时链接下载，识别后调用 `/tcb/batchdeletefile` 删除 | 不受请求体大小限制 | 多两次远程调用；要在云托管「微信令牌权限配置」里开通这两个接口；文件必须清理；H5 没有这条链路，dev 要另走一条 |

**决定方法**：实施第 0 步在体验版实测。

- 长边 1280px、JPEG 质量约 0.7 的照片一般在 150~300 KB，base64 后约大三分之一。
- 分别用约 300 KB、600 KB、1 MB 的 JSON 请求体，经 callContainer 调用一个测试接口，测完删除。
- 1 MB 稳定通过就选 A，否则选 B。

两种方式下，前端发起的都是写请求，`request<T>` 不自动重试（AGENTS.md §14）。

## 10. 识别服务选型

| 候选 | 已知情况（需在控制台复核） |
|---|---|
| 通义千问 VL（阿里云百炼） | 有 OpenAI 兼容接口。图片按像素折算 token（约 28×28 像素算 1 个，单张有上限）。百炼支持 JSON Schema 结构化输出，但文档的支持列表里没有明确列出 VL 系列。按 2024 年底公布的旧价估算，单张识别不到 1 分钱 |
| 腾讯混元视觉 | 与云托管同属腾讯云，账号与发票统一。混元正在迁移到 TokenHub，视觉模型的现价没查到 |
| 火山引擎豆包视觉 | 同为候选，未调研 |
| 腾讯云 OCR + 后端规则解析 | 结果稳定，但成分表版式很多，解析规则复杂，只作兜底备选 |
| Claude（Anthropic） | **不适用**：Anthropic 的 API 不对中国大陆提供服务，而后端部署在云托管上海 |

**评估方法**：

- 收集 30 张真实成分表照片，覆盖：横排和竖排、每 100g 与每份并列、只标 kJ、反光褶皱斜拍、新旧国标、进口英文标签。
- 每家各跑一遍，比较：
  - 字段全对率和计量基准判断正确率。
  - 耗时：P95 要求低于 8 秒，给 callContainer 的 15 秒上限留余量。
  - 单张成本。
  - 是否支持 Schema 约束输出。
  - 数据政策：是否用输入训练，能否关闭。
- 期望值整理成表格，并作为 §5 领域测试样例的来源。照片不进仓库。

## 11. 二期：菜品照片

- 模型返回最多 3 个候选菜品或食材，以及估计克重。后端在食材库（系统食材和本人的自定义食材）里按名称匹配，返回食材编码和建议克重。
- 用户选定、调整克重后，走现有餐单保存接口加入当天对应餐次。匹配不上的引导去新建食材。
- 界面上明确写"估算，误差可能较大"，不生成自定义食材。
- 依赖：系统食材库只有 35 种，匹配率会很低，需要先完成 TODO 里的"扩充系统食材库"。
- 使用单独的识别次数上限。

## 12. 前端

- `types.ts` 新增 `RecognizeFoodLabelCmd`、`CustomFoodDraftVo`，并补充 `NutritionErrorCode` 的 4009~4011 具名常量。`api/food.ts` 新增 `recognizeFoodLabel`。
- `food-edit` 页：
  - 增加识别按钮、识别中状态和回填逻辑。
  - 回填的字段高亮"请核对"，`notices` 显示在表单顶部。
  - 换算全部由后端完成，页面只负责展示。
- 选图和压缩用条件编译区分平台：
  - 小程序用 `uni.chooseMedia`（`sizeType: ['compressed']`）和 `uni.compressImage`；选 A 方式时，用 `FileSystemManager.readFile` 读成 base64。
  - H5 用 `uni.chooseImage`，再用 canvas 压缩后 `toDataURL`。
  - 具体 API 的平台支持以 uni-app 文档为准。
- 验证：
  - H5 用识别桩走通。
  - 微信开发者工具和真机上验证拍照、相册、隐私授权弹窗、10 秒内返回、失败后仍能手动填写。

## 13. 安全、隐私与成本

- **API Key**：只走环境变量，在云托管服务设置里配置，不写进任何提交的文件。
- **隐私保护指引**：要在小程序后台声明"选中的照片或视频信息"及其用途；未声明时 `chooseMedia` 会报 `api scope is not declared in the privacy agreement`。照片会发给第三方识别服务处理，这一点也要在指引里写明。这项与 TODO「P3 小程序隐私保护指引」一起做。
- **服务商数据政策**：优先选择承诺不用输入训练、或能关闭训练用途的服务商（评估项见 §10）。
- **成本**：
  - 每人每天 20 次。
  - 有总开关 `fitcraft.vision.enabled`。
  - 在服务商侧设置消费告警。
- **饱和脂肪和糖**：一期只展示。入库需要新增迁移、领域字段、表单字段，并评估在饮食评分里是否使用，建议在新国标实施（2027-03-16）前后再做。

## 14. 实施步骤

按 AGENTS.md §15 的落地顺序：

0. **实测与选型**：
   - 按 §9 实测 callContainer 的请求体上限，按 §10 评估 2~3 家服务商，确定传图方式和服务商。
   - 开通服务商账号、创建 API Key 需要维护者本人操作。
1. **领域**：`LabelBasis`、`NutritionLabelReading`、`CustomFoodDraft`、`LabelNotice`、换算与能量自洽检查、错误码 4009~4011，以及领域测试。
2. **应用**：两个端口、Cmd、Vo、Assembler、`FoodLabelAppService`，以及单元测试。
3. **迁移与持久化**：`V{下一个版本}__food_label_recognition_quota.sql`、`MySqlRecognitionQuotaStore`。
4. **基础设施**：识别桩、服务商客户端、`VisionProperties`，以及 `MockRestServiceServer` 测试。
5. **接口**：`FoodLabelCmdController` 和 OpenAPI 描述。
6. **规则同步**：
   - AGENTS.md §3.1 包表和 `ArchitectureTest` 增加 `infrastructure.vision`。
   - AGENTS.md §4 错误码段补充 4009~4011。
   - AGENTS.md §5 补充 `FITCRAFT_VISION_API_KEY`。
7. **前端**：类型、接口函数、`food-edit` 页；先用 H5 加识别桩走通，再在微信开发者工具和真机上验证。
8. **上线准备**：在小程序后台完善隐私保护指引，在云托管配置 API Key 和次数上限，用体验版验证。
9. **交付检查**：`mvn verify`、`npm run type-check`，同步 TODO.md。

## 15. 待决定事项

| 事项 | 建议 | 何时定 |
|---|---|---|
| 传图方式 A 或 B | 1 MB 稳定通过就选 A | 第 0 步实测后 |
| 识别服务商 | 评估后选全对率高、P95 耗时达标的一家 | 第 0 步评估后，需维护者开通并付费 |
| 每人每天次数 | 20 次 | 上线前按实际费用调整 |
| 修改食材时是否也能识别 | 一期不提供 | 一期上线后看反馈 |
| 饱和脂肪、糖是否入库 | 暂不入库 | 新国标实施前后 |

## 参考资料

- 新版营养标签国标发布（2025-03-27 发布，2027-03-16 实施，"1+6"）：[新华网](https://www.news.cn/food/20250409/767be7cb4fb847459e454f1e58c48b48/c.html)
- 云托管对象存储，小程序端上传：[微信开放文档](https://developers.weixin.qq.com/minigame/dev/wxcloudrun/src/development/storage/miniapp/upload.html)
- `wx.chooseMedia`：[微信开放文档](https://developers.weixin.qq.com/miniprogram/dev/api/wx.chooseMedia.html)
- 百炼结构化输出：[阿里云帮助中心](https://help.aliyun.com/zh/model-studio/qwen-structured-output)
- 通义千问 VL 计费（2024 年旧公告，价格以控制台为准）：[阿里云帮助中心](https://help.aliyun.com/zh/model-studio/qwen-vl-model-billing-notice)
- 腾讯混元价格：[腾讯云](https://cloud.tencent.com/product/hunyuan/pricing)
- `/tcb/batchdownloadfile`、`/tcb/batchdeletefile` 的请求字段目前没有在官方文档里核实（下载接口只在第三方博客里看到示例），选 B 方式前要核对微信官方接口文档。
