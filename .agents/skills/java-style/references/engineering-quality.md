# 工程质量细则（rationale 与正反例）

对应 `SKILL.md` §10–17。每一条先讲**为什么**，再给正反例。做重构、写新类、写测试、正式 Code Review 时通读本文；日常小改动按 SKILL.md 主文件的条目执行即可。示例用中性业务名（订单/商品/库存），术语以你所在项目为准。

## 1. 注释：必写范围与写什么

必写范围以 `SKILL.md` §8 为准（类、方法、属性全部必写，无豁免）。必写不等于凑字数——注释的信息量与"类型能否自解释"成反比，类型说不清的地方要写足：

- 实体字段 `protected String orderNo;`——类型说不出"这是外部系统单号，与本地单号一对一，回传对方系统时使用"这种业务信息，丢失后无人敢改。所以业务字段必写注释：

  ```java
  /** 外部系统交货单号，与本系统发货单一对一，回传对方系统过账时使用. */
  @Column(length = 20)
  protected String orderNo;
  ```

- 注入字段 `@Resource protected OrderManager orderManager;`——类型已说明大半，单行写清用途即可，如 `/** 订单管理，用于确认后回写单据状态. */`；不要写"订单管理器"这种复述类型的话。

- 方法 Javadoc 写业务含义而非参数复述：

  ```java
  /**
   * 释放冻结库存.
   *
   * <p>仅当单据状态为"已冻结"时可释放；释放后库存回到可用态并触发重新分配.
   *
   * @param orderId 冻结单 id.
   * @throws BusinessException 单据不存在或状态不允许释放时.
   */
  void releaseFrozenStock(Long orderId);
  ```

- "为什么"注释的典型场景：绕不开的 workaround（"对方接口要求空串而非 null，勿改"）、魔法数字的业务来源（"包装机最大托盘数"）、并发约束（"必须 REQUIRES_NEW，外层事务回滚不能影响防重记录"）。

**评审信号**：注释复述代码（"设置 name"）→ 删；注释与代码不一致 → 以代码意图为准修注释，并视为缺陷上报。

## 2. 方法长度与拆分：为什么是 50/80 行

人同时能跟踪的状态约为一屏；方法超 50 行几乎必然在做 ≥ 2 件事。80 行是硬上限（对齐《阿里巴巴 Java 开发手册》）。拆分不是机械切行数，而是**按职责切**：

拆分前（典型长方法骨架，~70 行）：

```java
public void confirmOrder(Long orderId) {
  // 查单 + 校验状态  (~10 行)
  // 校验库存是否满足  (~15 行)
  // 扣减冻结、恢复可用  (~20 行)
  // 通知下游 + 记录接口日志  (~15 行)
  // 更新单据状态  (~10 行)
}
```

拆分后：

```java
public void confirmOrder(Long orderId) {
  Order order = loadAndValidateOrder(orderId);
  Map<Long, BigDecimal> lockedQty = validateStockEnough(order);
  transferFrozenStock(order, lockedQty);
  notifyDownstreamAndLog(order);
}

private Order loadAndValidateOrder(Long orderId) { ... }
private Map<Long, BigDecimal> validateStockEnough(Order order) { ... }
private void transferFrozenStock(Order order, Map<Long, BigDecimal> lockedQty) { ... }
private void notifyDownstreamAndLog(Order order) { ... }
```

拆分收益：主方法变成业务流程目录，每个私有方法可独立评审；`validateStockEnough` 返回中间数据而非存成员变量（**避免用成员变量在方法间传状态**——可维护性最贵的反模式之一）。

**圈复杂度 15 上限**：分支/循环每多一层，测试路径翻倍。降复杂度三板斧：卫语句提前返回（干掉 else 嵌套）、表驱动（`Map<状态, 处理器>` 替代 switch 叠加）、拆方法。写完数一下：`if/for/while/case/catch/&&/||` 总数超过 10 就要动手术。

## 3. 性能：N+1 与 O(n²) 是业务系统 90% 的性能事故

**反例 1（N+1 查库）**——万级明细 × 每条一次查询：

```java
for (OrderDetail detail : details) {
  Item item = itemDao.findById(detail.getItemId());  // 循环内逐条查库
  if ("Y".equals(item.getInspectionFlag())) { ... }  // 顺带：魔法值
}
```

**正例**——一次 in 查询 + 建 Map 索引：

```java
Set<Long> itemIds = details.stream().map(OrderDetail::getItemId)
    .collect(Collectors.toSet());
Map<Long, Item> itemMap = itemDao.findByIds(itemIds).stream()
    .collect(Collectors.toMap(Item::getId, Function.identity()));
for (OrderDetail detail : details) {
  Item item = itemMap.get(detail.getItemId());
  ...
}
```

（`findByIds` 以项目 DAO/Mapper 实际提供的批量方法为准，写前先确认。）

**反例 2（O(n²) 匹配）**：

```java
for (OrderDetail od : orderDetails) {
  for (SoDetail so : soDetails) {              // 两层循环按单号匹配
    if (od.getOrderNo().equals(so.getOrderNo())) { ... }
  }
}
```

**正例**——`Map<String, List<SoDetail>> byNo = soDetails.stream().collect(Collectors.groupingBy(SoDetail::getOrderNo));` 然后单层循环 `byNo.get(od.getOrderNo())`。

**数量级决策表**：

| 数据量 | 态度 |
|---|---|
| < 100 | O(n²) 可接受，可读性优先 |
| 100 – 1万 | 必须避免 O(n²) 与循环内查库 |
| > 1万 或高频接口（每单/每秒触发） | 建索引、批量、分页；方案里写数量级估算 |
| 导入/对账/跑批 | 默认按万级设计，禁止逐条 insert/update（用批量 API） |

**内存机制的正确用法**（利用 JVM，不跟 JVM 对抗）：

- 循环内 `+=` 拼接字符串 → `StringBuilder result = new StringBuilder(256);`。
- 已知大小的 `new ArrayList<>()` → `new ArrayList<>(details.size())`（省 3–4 次扩容拷贝）。
- 热点累加 `Long totalQty`（装箱）→ `long totalQty` 基本类型累加。
- **static Map 缓存**：必须有失效/淘汰策略并在注释写明口径，否则就是内存泄漏定时炸弹。
- **ThreadLocal**：`try { ... } finally { CONTEXT.remove(); }`——线程池线程复用，残留会串用户/串数据源（多数据源路由场景尤其危险）。
- 伪优化黑名单（无 profile 证据不做）：手工对象池、`char[]` 替代 String、为省一次 `new` 把状态提到成员变量、提前 null 判断"优化"。

## 4. 设计模式：两问决定用不用

新增抽象前两问：**现在有几个实现？现在有几处调用？** 任一答案为 1，就不该有这层抽象（框架约定的继承体系除外——那是框架定的，不是你发明的）。

**该用策略分发的信号**——类型分发 if/else ≥ 4 分支且业务上还会加：

```java
// 反例：每加一种报文改一次这里
if ("PO".equals(msgType)) { ... }
else if ("SO".equals(msgType)) { ... }
else if ("ASN".equals(msgType)) { ... }
else { throw new BusinessException("不支持的报文类型"); }
```

```java
// 正例：容器自动注册，新类型=新类，不改分发器
@Component("poMessageHandler")
public class PoMessageHandler implements MessageHandler { ... }

// 分发处：Spring 按 bean 名自动收集为 Map
@Autowired
private Map<String, MessageHandler> handlers;
MessageHandler handler = handlers.get(msgType.toLowerCase() + "MessageHandler");
```

注意克制：分支固定且就 2–3 个，if/else 就是最好的设计模式。

**Builder**——参数 ≥ 5 或可选参数多时：

```java
QueryCondition condition = QueryCondition.builder()
    .warehouseCode(whCode)
    .itemCode(itemCode)
    .includeLocked(Boolean.TRUE)
    .build();
```

lombok `@Builder` 一行搞定，不手写 Builder 类；配合 `@Accessors(chain = true)` 即得链式 setter。

**反模式清单**（评审见到即提出）：单实现接口、只被调用一次的"通用"工具、手写单例（IoC 容器就是单例容器）、自造 SPI/回调机制（框架的 bean 覆盖 + 事件机制通常已经是了）。

需要某模式的参考实现时，可查 [iluwatar/java-design-patterns](https://github.com/iluwatar/java-design-patterns)（130+ 模式的教学实现，按模式名检索对应目录）——只取实现骨架，套用前先过上面的两问；该仓库自己也强调 KISS/YAGNI 优先。

## 5. 函数式建模：ADT、穷尽性、折叠与 Stream

**舒适区**（用 Stream，删掉手写循环样板）：

```java
// 分组建索引
Map<Long, List<Box>> boxesByLoc = boxes.stream()
    .collect(Collectors.groupingBy(Box::getLocId));

// 过滤 + 投影 + 聚合
BigDecimal totalAvailable = inventories.stream()
    .filter(i -> !Boolean.TRUE.equals(i.getLocked()))
    .map(Inventory::getQty)
    .reduce(BigDecimal.ZERO, BigDecimal::add);
```

**出界即退回循环**（可读性止损）：

```java
// 反例：嵌套 lambda + 链内查库副作用 + 5 步以上，没人能一眼看懂
list.stream().filter(x -> {
  Config c = configDao.load(x.getId());   // 副作用，禁止
  return ...;
}).flatMap(...).sorted(...).peek(...).collect(...);
```

**Optional 正确姿势**：

```java
// 正：返回值防护 + 链式
String locCode = Optional.ofNullable(inventory)
    .map(Inventory::getLocCode)
    .orElse(StringUtils.EMPTY);

// 反：字段类型用 Optional、方法参数用 Optional、isPresent()+get() 裸奔
```

**parallelStream 一律禁用**的根因：业务请求线程绑着 Spring 事务（Connection 绑在 ThreadLocal）与会话上下文，ForkJoinPool 工作线程没有这些——事务失效、数据源路由错乱、ThreadLocal 取到别人的值，全是隐形故障；且并行开销在万级以下常常是负收益。真有大批量 CPU 任务，用受控线程池 + 明确无事务的纯计算。

**ADT 建模：枚举是最朴素的代数数据类型**——值域封闭的业务概念（状态、类型、报文种类）直接建模为枚举，常量携带字段与行为：

```java
public enum MessageType {
  PO("采购入库"), SO("销售出库"), ASN("到货通知");

  private final String label;
  MessageType(String label) { this.label = label; }
  public String getLabel() { return label; }
}
```

**变体携带异构数据时，手写封闭类型**（私有构造器封死继承 + 静态工厂 + visitor 接口；derive4j 生成的就是这个结构的手写版）——新增变体必须改 `Cases` 接口，所有匹配点立刻编译报错：

```java
public abstract class ShipmentEvent {
  private ShipmentEvent() {}                     // 封闭：包外无法新增变体
  public abstract <R> R match(Cases<R> cases);

  public interface Cases<R> {
    R Created(String orderNo);
    R Loaded(String orderNo, String truckNo);
    R Cancelled(String orderNo, String reason);
  }

  public static ShipmentEvent created(String orderNo) {
    return new ShipmentEvent() {
      @Override public <R> R match(Cases<R> cases) { return cases.Created(orderNo); }
    };
  }
  // loaded(...) / cancelled(...) 工厂同理
}
```

适用条件见 SKILL.md §14：分支逻辑出现 ≥ 2 处才值得这层编码。样板可用 derive4j 注解处理器编译期生成（零运行时依赖），团队引入前先评估理解成本。

**穷尽性兜底 idiom**——枚举 switch 列全分支后仍保留 default 抛异常，新增枚举值第一时间暴露而非静默漏过：

```java
switch (order.getStatus()) {
  case DRAFT: ...; break;
  case CONFIRMED: ...; break;
  case CANCELLED: ...; break;
  default: throw new IllegalStateException("未处理的状态: " + order.getStatus());
}
```

**折叠（catamorphism）**：树形结构把"按类型分派 + 子节点递归"的骨架收敛到一处，业务语义只写"每类节点如何由子结果合成"——反例是每个业务各复制一套递归，改结构时漏改一处：

```java
// 分派集中在一处；新增节点类型只会在这里暴露
int totalHeadcount(OrgNode node) {
  if (node instanceof Dept) {                    // 叶子节点
    return ((Dept) node).getHeadcount();
  }
  Org org = (Org) node;                          // 分支节点
  return org.getChildren().stream().mapToInt(this::totalHeadcount).sum();
}
```

求最大层级、统计某类节点等业务复用同一分派结构，只换"合成结果"的那一行。

## 6. 魔法值与冗余：Rule of Three

**魔法值判定流程**：

```
字面量出现 → 携带业务含义？（阈值/状态码/类型标记/单位/开关字符串）
  ├─ 否（循环下标 0/1、-1 表不存在、众所周知值）→ 直接用
  └─ 是 → 值域封闭吗？（状态、类型，还会枚举出全部取值）
        ├─ 是 → 定义枚举（可携带含义与行为）
        └─ 否 → static final 常量，第 2 次出现前必须提取
```

最危险的是字符串开关（`"Y"` vs `"y"`，编译器不查）和裸数字状态码（`status == 3` 是什么意思没人知道）。

同一逻辑**第 3 次**出现才提取（前两次你还不确定它们真的一样），提取去向由作用域决定：

| 复用范围 | 去向 |
|---|---|
| 仅本类 | 私有方法 |
| 本模块多类 | 模块内 util / 公共 Manager |
| 跨模块 | 项目公共模块（以项目 AGENTS.md 约定的模块为准） |

**写新工具方法前**：先搜项目公共模块现有工具、再想既有工具库（hutool、commons-*）——最常见的失败是给已有三套生态的项目写了第四套。

**删除清单**（评审逐项过）：注释掉的代码、无引用私有成员、`System.out.println` / `e.printStackTrace()`（用 slf4j）、空 try-catch 包裹（要么处理要么别接）、永不进入的分支（上游已做过的防御检查）、复制来的 import 与注释。

**复用的边界**：对外接口 DTO 不复用内部实体；两个类"恰好都要"的逻辑若属于不同业务域，复制一小段比强行抽公共组件造成的错误耦合便宜——复用是手段不是 KPI。

## 7. 测试：写法细则与正反例

**单测骨架（AAA + 命名自解释）**——以 JUnit 4 + Mockito 为例（JUnit 4.12 没有 `assertThrows`，项目也未引入 AssertJ；JUnit 5 / AssertJ 项目按其写法替换）：

```java
@Test
public void confirmOrder_stockNotEnough_throwsBusinessException() {
  // Arrange
  Order order = new Order();
  order.setId(1L);
  order.setStatus(OrderStatus.FROZEN);
  when(orderDao.load(Order.class, 1L)).thenReturn(order);
  when(stockDao.findAvailable(anyLong())).thenReturn(BigDecimal.TEN);   // 需求 100

  // Act & Assert
  try {
    orderService.confirmOrder(1L);
    fail("库存不足时应抛出 BusinessException");
  } catch (BusinessException ex) {
    assertTrue(ex.getMessage(), ex.getMessage().contains("库存不足"));
  }
  verify(orderDao, never()).store(any());   // 失败路径不落库
}
```

要点：
- **JUnit 4 测试方法必须 `public void`**，包级可见的方法运行时直接报错；测试类由 Surefire 按 `*Test` 发现。
- 只需断言异常类型时可用 `@Test(expected = BusinessException.class)`；要同时断言消息或副作用时用上面的 `try/fail/catch`。
- DAO 的方法名以项目实际 DAO 为准（示例中的 `load/store` 只示意），不要假设返回 `Optional`。
- 依赖用 `mock(...)` 创建，在 `@Before` 中手工注入被测对象，不启动 Spring。

**为什么不起 Spring 容器**：容器启动秒级→分钟级，且依赖真实中间件后测试变得脆弱（网络抖动/数据残留导致偶发红）。mock 依赖即可覆盖 90% 业务逻辑；容器级测试留给极少数装配验证场景。

**反例清单**：

```java
// 反例 1：无断言——"跑过"不等于"对"
@Test
public void testConfirm() { orderService.confirmOrder(1L); }

// 反例 2：断言实现细节——重构即碎
verify(orderDao, times(1)).findById(1L);  // 精确次数耦合实现；断言业务副作用可以（正例的 never() 断言的是"失败不落库"这一业务行为）

// 反例 3：一个测试叠三个场景，红了不知道哪段挂
@Test
public void testAll() { 测正常(); 测边界(); 测异常(); }

// 反例 4：依赖执行顺序与共享状态
private Order shared;   // 上一个测试 set，下一个测试 get
```

**修 bug 的正确姿势**：先写复现测试（用 bug 的现象断言，确认它红）→ 修代码 → 确认变绿 → 提交（测试与修复一起）。没有复现测试的 bug 修复等于赌它不会回来。

**边界覆盖清单**：null / 空集合 / 0 / 负数 / 超上限 / 重复值 / 并发场景（单线程模拟两个请求先后到达的时序即可，不必真起线程）。

## 8. 可读性/可维护性：评审视角

- **卫语句**把"查无此单"这类异常路径先打发走，主逻辑零嵌套。超过 3 层嵌套的方法，90% 能用卫语句 + 提前返回拍平。
- **成员变量传状态**是最大坏味道：方法 A 设置成员、方法 B 读取——调用顺序成了隐形协议，线程下还是竞态。方法间传数据走参数和返回值。
- **日志断点**思维：事后排查线上问题时，你希望当时打了几行什么日志？入口（关键参数）、决策点（为什么走了这支）、外部交互（发了什么报文）、状态变更。
- **改动的连带责任**：改行为 → 同步改 Javadoc；改公共方法签名 → 全仓搜索引用，**包括非代码引用**（配置文件、XML 里写的方法名、反射调用——编译器查不出）。

## 9. 评审流程（正式 Code Review 按此顺序）

1. **正确性**：业务逻辑对不对——比一切规范优先。
2. **性能红线**（§3）：N+1、O(n²)、循环内远程调用、批量场景逐条写库。
3. **测试**（§7）：新逻辑有没有测试、修 bug 有没有复现测试、断言是否有效。
4. **结构**（§2/§8）：方法长度/复杂度/嵌套、成员变量传状态、死代码/重复。
5. **异常/日志/并发**（SKILL.md §12）：空 catch、大网兜底、敏感信息入日志、共享可变成员、SDF。
6. **注释**（§1）：业务字段、公共方法 Javadoc、注释与代码一致性。
7. **抽象合理性**（§4/§6）：单实现接口、无证据抽象、第四套轮子。
8. **格式**（SKILL.md §1–7）：机械项最后看，明显处点到即止，不做格式洁癖式重排。
