package com.fitcraft.bootstrap.config;

import com.fitcraft.domain.body.MetabolismCalculator;
import com.fitcraft.domain.nutrition.DietEvaluator;
import com.fitcraft.domain.nutrition.DietFixCalculator;
import com.fitcraft.domain.nutrition.SmartSwapFinder;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.PlanSafetyChecker;
import com.fitcraft.domain.plan.WeekMenuPlanner;
import com.fitcraft.domain.report.BodyReportCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 领域服务装配：领域层不依赖 Spring，无状态领域服务在这里注册为单例 Bean.
 *
 * @author wbh.
 * @since 2026/12/15 06:52:37.
 */
@Configuration(proxyBeanMethods = false)
public class DomainServiceConfig {

  /**
   * 注册基础代谢计算领域服务.
   *
   * @return 基础代谢计算器.
   */
  @Bean
  public MetabolismCalculator metabolismCalculator() {
    return new MetabolismCalculator();
  }

  /**
   * 注册每日目标计算领域服务.
   *
   * @return 每日目标计算器.
   */
  @Bean
  public DayTargetCalculator dayTargetCalculator() {
    return new DayTargetCalculator();
  }

  /**
   * 注册方案安全把关领域服务.
   *
   * @return 安全把关检查器.
   */
  @Bean
  public PlanSafetyChecker planSafetyChecker() {
    return new PlanSafetyChecker();
  }

  /**
   * 注册一周餐单装配领域服务.
   *
   * @param dayTargetCalculator 每日目标计算器.
   * @return 一周餐单装配器.
   */
  @Bean
  public WeekMenuPlanner weekMenuPlanner(DayTargetCalculator dayTargetCalculator) {
    return new WeekMenuPlanner(dayTargetCalculator);
  }

  /**
   * 注册饮食评分领域服务.
   *
   * @return 饮食评分器.
   */
  @Bean
  public DietEvaluator dietEvaluator() {
    return new DietEvaluator();
  }

  /**
   * 注册一键补足份量计算领域服务.
   *
   * @return 一键补足份量计算.
   */
  @Bean
  public DietFixCalculator dietFixCalculator() {
    return new DietFixCalculator();
  }

  /**
   * 注册等值换菜领域服务.
   *
   * @return 换菜查找器.
   */
  @Bean
  public SmartSwapFinder smartSwapFinder() {
    return new SmartSwapFinder();
  }

  /**
   * 注册阶段身体报告领域服务.
   *
   * @return 身体报告计算器.
   */
  @Bean
  public BodyReportCalculator bodyReportCalculator() {
    return new BodyReportCalculator();
  }
}
