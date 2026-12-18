package com.fitcraft;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * DDD 分层守护：依赖方向、领域层纯净性与关键命名约定，违反即构建失败.
 *
 * <p>规则口径见 AGENTS.md §3；Maven 模块依赖已经挡住大部分反向依赖，这里补齐模块内看不出的约束.
 *
 * <p>包结构：基础设施层先按技术分（persistence、wechat），持久化再按上下文分.
 *
 * <p>persistence 下的 table 子包是 MyBatis-Flex APT 生成的 TableDef.
 *
 * <p>接口层的 auth 是全局鉴权机制（拦截器、@CurrentUser、@PublicApi），不是上下文.
 *
 * @author wbh.
 * @since 2026/12/15 06:57:20.
 */
@AnalyzeClasses(packages = "com.fitcraft", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  /** 限界上下文包名，各层同名（AGENTS.md §3.1）. */
  private static final String CONTEXTS = "(identity|body|report|nutrition|training|plan)";

  /** 上下文包或 shared 包；shared 放跨上下文共享的代码. */
  private static final String CONTEXT_OR_SHARED = "(" + CONTEXTS + "|shared)";

  /** 包内直接放的类名（含内部类），不允许再往下分子包. */
  private static final String CLASS_NAME = "\\.[^.]+";

  /** 允许的类全名：层 → 上下文 → 类，层的根包不直接放类（例外见类注释）. */
  private static final String PACKAGE_LAYOUT =
      "com\\.fitcraft\\.(FitCraftApplication.*"
          + "|bootstrap\\.config"
          + CLASS_NAME
          + "|domain\\."
          + CONTEXT_OR_SHARED
          + CLASS_NAME
          + "|application\\."
          + CONTEXT_OR_SHARED
          + CLASS_NAME
          + "|infrastructure\\.persistence\\."
          + CONTEXT_OR_SHARED
          + "(\\.table)?"
          + CLASS_NAME
          + "|infrastructure\\.wechat"
          + CLASS_NAME
          + "|interfaces\\.web\\.("
          + CONTEXT_OR_SHARED
          + "|auth)"
          + CLASS_NAME
          + ")";

  /** 分层依赖方向：interfaces → application → domain ← infrastructure，bootstrap 只做装配. */
  @ArchTest
  static final ArchRule LAYER_DEPENDENCIES =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .layer("Interfaces")
          .definedBy("com.fitcraft.interfaces..")
          .layer("Application")
          .definedBy("com.fitcraft.application..")
          .layer("Domain")
          .definedBy("com.fitcraft.domain..")
          .layer("Infrastructure")
          .definedBy("com.fitcraft.infrastructure..")
          .layer("Bootstrap")
          .definedBy("com.fitcraft", "com.fitcraft.bootstrap..")
          .whereLayer("Interfaces")
          .mayOnlyBeAccessedByLayers("Bootstrap")
          .whereLayer("Infrastructure")
          .mayOnlyBeAccessedByLayers("Bootstrap")
          .whereLayer("Application")
          .mayOnlyBeAccessedByLayers("Interfaces", "Infrastructure", "Bootstrap")
          .whereLayer("Bootstrap")
          .mayNotBeAccessedByAnyLayer();

  /** 领域层不依赖任何框架：不引用 Spring、MyBatis、Servlet、Jackson. */
  @ArchTest
  static final ArchRule DOMAIN_IS_FRAMEWORK_FREE =
      noClasses()
          .that()
          .resideInAPackage("com.fitcraft.domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework..",
              "com.mybatisflex..",
              "org.apache.ibatis..",
              "jakarta.servlet..",
              "jakarta.persistence..",
              "tools.jackson..",
              "com.fasterxml.jackson..")
          .because("领域层只表达业务规则，框架能力经端口由外层提供");

  /** 应用层不感知 HTTP 与持久化技术. */
  @ArchTest
  static final ArchRule APPLICATION_IS_TECHNOLOGY_AGNOSTIC =
      noClasses()
          .that()
          .resideInAPackage("com.fitcraft.application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework.web..",
              "jakarta.servlet..",
              "com.mybatisflex..",
              "org.apache.ibatis..")
          .because("应用层只编排用例，技术细节由 infrastructure 适配器实现端口");

  /** 接口层只能经应用服务访问领域，不得直接调用仓储. */
  @ArchTest
  static final ArchRule INTERFACES_DO_NOT_TOUCH_REPOSITORIES =
      noClasses()
          .that()
          .resideInAPackage("com.fitcraft.interfaces..")
          .should()
          .dependOnClassesThat()
          .haveSimpleNameEndingWith("Repository")
          .because("控制器只做协议转换，业务编排在应用层");

  /** 持久化映射 Row 只在 infrastructure 内可见. */
  @ArchTest
  static final ArchRule ROWS_STAY_IN_INFRASTRUCTURE =
      classes()
          .that()
          .haveSimpleNameEndingWith("Row")
          .should()
          .resideInAPackage("com.fitcraft.infrastructure.persistence..")
          .andShould()
          .onlyBeAccessed()
          .byAnyPackage("com.fitcraft.infrastructure..");

  /** 控制器按上下文放在接口层 interfaces.web.<上下文>，不放进 shared、auth. */
  @ArchTest
  static final ArchRule CONTROLLERS_LIVE_IN_INTERFACES =
      classes()
          .that()
          .haveSimpleNameEndingWith("Controller")
          .should()
          .haveNameMatching("com\\.fitcraft\\.interfaces\\.web\\." + CONTEXTS + CLASS_NAME);

  /** 控制器按读写拆分：写接口 XxxCmdController，读接口 XxxQueryController. */
  @ArchTest
  static final ArchRule CONTROLLERS_SPLIT_BY_CMD_AND_QUERY =
      classes()
          .that()
          .haveSimpleNameEndingWith("Controller")
          .should()
          .haveSimpleNameEndingWith("CmdController")
          .orShould()
          .haveSimpleNameEndingWith("QueryController");

  /** 仓储实现放在 infrastructure，并以 RepositoryImpl 结尾. */
  @ArchTest
  static final ArchRule REPOSITORY_IMPLS_LIVE_IN_INFRASTRUCTURE =
      classes()
          .that()
          .haveSimpleNameEndingWith("RepositoryImpl")
          .should()
          .resideInAPackage("com.fitcraft.infrastructure.persistence..");

  /** 包结构按「层 → 限界上下文」组织，各层的上下文包同名；新增上下文时同步 CONTEXTS 与 AGENTS.md §3.1. */
  @ArchTest
  static final ArchRule PACKAGES_FOLLOW_LAYER_AND_CONTEXT =
      classes().should().haveNameMatching(PACKAGE_LAYOUT).because("包名统一才能按上下文定位代码，杂项类不堆在层的根包里");
}
