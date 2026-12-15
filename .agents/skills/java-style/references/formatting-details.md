# Google Java Style 格式化细则

主文件（`SKILL.md`）覆盖日常 90% 的场景；本文是边角细则，写复杂签名、长链式调用或做正式代码评审时对照使用。

## 1. 断行位置（§4.5）

**语法优先原则**：优先在更高层级的语法边界断行（完整语句 > 子表达式 > 单个操作数），断行点尽量少。

- **非赋值运算符处断行时，断在符号之前**（与多数语言习惯相反）：

  ```java
  int sum = a
      + b
      + c;
  if (isValid
      && quantity > 0
      && warehouse != null) {
  ```

  该规则同样适用于这些"类运算符"符号：点分隔符 `.`、类型上界中的 `&`（`<T extends Foo & Bar>`）、多重 catch 的 `|`（`catch (FooException | BarException e)`）。

- **赋值运算符处断行时，断在符号之后**（两种都合法，统一用"后"）：

  ```java
  int longVariableName =
      anExpression + anotherExpression;
  ```

- **方法/构造器签名过长**：在每个 `,` 后断行；若参数本身太长，参数可再单独折行。方法名与 `(` 之间不断行，`(` 后不断行：

  ```java
  public void processOrder(
      Order order, String warehouseCode, int quantity) {
  ```

- **链式调用**：需要折行时每个 `.` 调用独占一行（IDEA/Eclipse 都是这个对齐方式）：

  ```java
  List<String> locCodes = inventoryService.listBySku(skuId)
      .stream()
      .filter(i -> i.getQty() > 0)
      .map(Inventory::getLocCode)
      .collect(Collectors.toList());
  ```

- **续行缩进**：+4 空格起步，或更多以对齐到同一语法结构；同一表达式内保持一致。

- **不断行的地方**：方法名与 `(` 之间；`,` 与其前面的 token 之间；`.` 与其前面的标识符之间（点要么不换行，要么换在点前面）。

## 2. lambda（§6.2）

- 能一行放下就一行放下。
- **单参数且类型可推断时不写小括号**：`x -> x + 1`，不是 `(x) -> x + 1`。
- **不冗余声明参数类型**：编译器能推断就省略。
- 块体 lambda（多语句）必须用大括号和 `return`。

## 3. 数组初始化器（§4.8.3.2）

- 行内式：`new int[] {0, 1, 2, 3}`——`{` 前一个空格，元素间逗号后一个空格。
- 块状式（初始化器本身嵌套或过长时）：每个元素可独占一行，`{` 与 `}` 各占一行时也行，`;` 单独收尾。
- C 风格声明 `String[] args`；Java 风格 `String args[]` 禁用。

## 4. 枚举（§4.8.1）

- **无方法且无文档注释的枚举**可写成数组式单行（见主文件 §6）。
- **有方法或有文档**的枚举按普通块格式写：

  ```java
  /**
   * 文件下载时的处理方式.
   *
   * @author 作者.
   * @since 2026/10/21 23:05:00.
   */
  private enum ServeFileAction {
    /** 显示本地文件内容. */
    SERVE,
    /** 保存为本地文件. */
    SAVE;

    /** 处理方式的中文说明，用于页面展示. */
    private String description;

    /**
     * 返回处理方式的中文说明.
     *
     * @return 页面展示用的说明文字.
     */
    String getDescription() {
      return description;
    }
  }
  ```

## 5. 注解（§4.8.5）

- 类、方法、构造器上的注解：每条独占一行，随后的声明另起。
- 字段上的注解：可与字段同行（如 `@Resource protected OrderManager orderManager;`）。
- 局部变量的注解：与其同行。
- 数组值注解在单元素时可省略花括号：`@SuppressWarnings("unchecked")`。

## 6. 注释（§4.8.6–4.8.9）

- 块注释与被注释代码同缩进；`*` 对齐成一列。
- 顶层文件注释描述类的内容、用途；只写对读者有信息量的内容，不复述代码本身。
- 行注释 `//`：斜线后一个空格；多行连续行注释各自带 `//`（不用块注释跨多行叙述）。

## 7. Javadoc 完整规则（§7）

- **单行与多行**：属性一律单行式 `/** 说明. */`；类注释含 `@author`、`@since`，总是多行式；方法有标签或多段正文时用多行式，`/**`、` */` 分别独占一行，中间 ` *` 对齐，没有标签时可用单行式（Google Style §7.1.1，google-java-format 会自动收成单行）。必须写注释的范围以 `SKILL.md` §8 为准（无豁免）。
- **句末标点**：说明文字、标签描述及类头 `@author`、`@since` 行均以英文句点 `.` 结尾。
- **摘要片段**（首句）：主语是被声明的实体，第三人称动词。类写"一个 X 用于 Y"，方法写"返回 X / 做 Y"。不用 "This method returns…" 这种以方法自身开头的第一人称。
- **空行分隔**：摘要句结束后空一行再写正文或标签，用单独的 ` *` 表示空行；只有摘要时不额外留空行。
- **标签顺序**：类头为 `@author` → `@since`；方法为 `@param` → `@return` → `@throws`。每个标签独立一行，标签与参数名/异常类型之间用一个空格，名称/类型与描述之间至少一个空格，允许同组对齐。
- **创建时间**：新增类的 `@since` 使用实际创建时间，格式为 `yyyy/MM/dd HH:mm:ss.`；示例中的日期仅示范格式。已有作者和创建时间保留原信息，后续修改不刷新创建时间，不虚构缺失信息。
- **HTML**：Javadoc 内可用有限 HTML（`<p>`、`<ul>`、`<code>`）；`<`、`>`、`&` 需转义为 `&lt;` `&gt;` `&amp;`；除内联标签（`@param`、`@link` 等）外，`@` 开头的内容要用 `{@code @Override}` 这类方式书写。
- **标签描述一行写完**：机检按行检查标签描述是否以 `.` 结尾，换行续写会被误报；说明较长时放到摘要后的正文段落里。
- 项目如有更具体的类头注释约定，以项目 AGENTS.md 为准；不得编造作者姓名或邮箱。

类、方法和属性的格式模板如下；方法标签按实际签名填写（有参数写 `@param`，非 `void` 写 `@return`，有异常写 `@throws`）：

```java
/**
 * 这是一个类注释.
 *
 * @author 作者.
 * @since 2026/10/21 23:05:00.
 */

/**
 * 这是一个方法上的注释.
 *
 * @param objectName 对象名.
 * @param response  响应.
 * @return 返回值的业务含义.
 * @throws IOException 这是一个异常示例.
 */

/** 这是一个属性上的注释. */
```

评审流程统一见 `engineering-quality.md` §9（格式项已包含在评审顺序中）。
