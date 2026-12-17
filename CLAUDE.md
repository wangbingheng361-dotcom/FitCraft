# CLAUDE.md

@AGENTS.md

> 项目规则只以上面导入的 `AGENTS.md` 为准（技术栈、DDD 分层与命名、接口契约、安全、持久化、测试、机检、前端约定、交付清单）。本文件只写 Claude Code 专属的做法和维护者本机的环境，**不重复、不改写 AGENTS.md 的内容**。

## 技能

- **java-style**：正文在 `.agents/skills/java-style/`，与其它代理共用；`.claude/skills/java-style/SKILL.md` 只是让 Claude Code 自动触发的入口，不含规则。凡是写、改、评审 Java（含测试），即使技能没有自动触发，也先用 Read 读正文 `SKILL.md` 和需要的 `references/`，交付前过完 §18 自查清单。项目对通用条款的覆盖见 AGENTS.md §0、§10、§11。

## 机检

- 本项目没有配置编辑即检的 hook。改完 Java 后在 `backend/` 下先 `spotless:apply`，再至少对改动模块跑一次 `validate`（Spotless 检查 + Checkstyle），交付前跑完整的 `verify`。
- Checkstyle 的提示是中文（如“需要Javadoc注释 @throws”），按提示修正后重跑，不要为了通过检查而放宽 `config/checkstyle/checkstyle.xml`；确实需要调整规则时先说明理由并同步 AGENTS.md §13。

## 本机环境（维护者的 macOS）

- PATH 上的默认 JDK 是 21，不能用来构建。**每条 Maven 命令都要设置 JDK 25**：`JAVA_HOME=$(/usr/libexec/java_home -v 25)`。Shell 状态不跨命令保留，每次都要带上。
- 全局 `~/.m2/settings.xml` 指向的私服在本机网络下不可达，构建时用仓库里的 `-s .mvn/central-settings.xml`（镜像 id 为 `central`，指向阿里云的 Maven Central 镜像）。不要修改全局 settings。
- 本地仓库里的依赖都是经 id 为 `central` 的镜像下载的，换用全局 settings 时 Maven 会报 `present, but unavailable` 并拒绝使用缓存。IDEA 里要在本项目的 Maven 设置中把 User settings file 覆盖为 `backend/.mvn/central-settings.xml`，并把 `backend/pom.xml` 添加为 Maven 项目（仓库根目录没有 pom）。
- 依赖已缓存时优先离线 `-o`；缺依赖时去掉 `-o` 在线补一次。大文件下载偶尔中断（`Premature end of Content-Length`），重试即可。
- MySQL 通过 Homebrew services 运行在本机默认端口，`root` 无口令。后端已不使用 Redis（AGENTS.md §7），本机 Redis 不必启动。`dev` profile 会自动创建 `fitcraft` 库并执行 Flyway 迁移。
- 本机 MySQL 没有导入时区表，这是 JDBC URL 使用 `+08:00` 偏移的原因（AGENTS.md §6）。
- Node 24、npm 10；npm 使用默认的 npmjs 源，速度较慢，安装依赖放后台运行。
- 个人路径和本机细节只写在本节，不写进 AGENTS.md。

```bash
# 格式化 + 完整构建（在 backend/ 下）
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -s .mvn/central-settings.xml -o -q spotless:apply
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -s .mvn/central-settings.xml -o verify

# 只检查某个模块的格式与 Checkstyle
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -s .mvn/central-settings.xml -o validate -pl fitcraft-domain

# 运行指定测试
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -s .mvn/central-settings.xml -o test -pl fitcraft-domain "-Dtest=MetabolismCalculatorTest"

# 本地启动（先 install，再用 dev profile 启动打好的包）
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -s .mvn/central-settings.xml -o install -DskipTests
"$(/usr/libexec/java_home -v 25)/bin/java" -jar fitcraft-bootstrap/target/fitcraft.jar --spring.profiles.active=dev

# 前端（在 frontend/ 下）
npm run dev:h5
npm run type-check
```

- zsh 会展开 `*`，含通配符的参数（如 `-Dtest=*AppServiceTest`）要加引号。
- 启动后端、前端开发服务器这类长时间运行的命令放后台，等就绪日志（`Started FitCraftApplication`）出现后再调接口；用完后停掉自己启动的进程。
- 用 `java -jar` 运行时，**重新打包前先停掉进程**：`install`/`package` 会覆盖正在运行的 `fitcraft.jar`，之后的请求会因读取嵌套 jar 失败（`EOFException`）而挂起。

## 联调与验证

- 后端改动后用 `curl` 实测接口：`POST /api/v1/auth/wechat-login`（dev 桩接受任意 code）拿令牌，再带 `Authorization: Bearer <token>` 调其它接口。输出里出现令牌时先打码再展示。
- 前端改动后用内置浏览器打开 H5（`npm run dev:h5`，默认 `http://localhost:5173`）实际点一遍改动的页面；小程序端的表现需要在微信开发者工具里确认，没确认的如实说明。

## 回答与交付

- **不谎称已验证**：没跑的构建、测试、页面操作如实写“未执行”。测试是否真的执行，以 Maven 输出的 `Tests run:` 和 `target/surefire-reports/` 为准。
- 交付总结按 AGENTS.md §16 的清单逐项说明，并列出需要在微信开发者工具或真机上**手动验证**的范围。
- 与用户用中文沟通；代码标识符、接口路径、错误码保持原样。
