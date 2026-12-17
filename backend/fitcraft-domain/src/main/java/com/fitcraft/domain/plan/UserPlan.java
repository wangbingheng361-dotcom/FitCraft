package com.fitcraft.domain.plan;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 用户方案聚合根：每个用户一份，记录正在执行（或已结束）的方案及其参数快照.
 *
 * <p>启用时复制方案参数，内置方案之后调整不影响已在执行的用户；切换方案即用新方案重新开始. 新建走 {@link #start}，{@code builder()} 只供仓储重建.
 *
 * @author wbh.
 * @since 2026/12/16 21:59:40.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class UserPlan {

  /** 自定义方案的分周阶段，取自原型的自定义方案默认值. */
  public static final List<PlanPhase> CUSTOM_PLAN_PHASES =
      List.of(
          new PlanPhase(1, "适应启动", "熟悉自定义节奏，建立饮食记录"),
          new PlanPhase(2, "稳定执行", "按练吃日历精准执行"),
          new PlanPhase(3, "阶段微调", "结合体重趋势动态修正热量"),
          new PlanPhase(4, "复盘评估", "生成周期报告并规划下阶段"));

  /** 主键，未持久化时为 null. */
  private final Long id;

  /** 所属用户 id，与方案一对一. */
  private final Long userId;

  /** 来源内置方案编码；自定义方案为 null. */
  private String templateCode;

  /** 方案名称. */
  private String name;

  /** 周期周数. */
  private int durationWeeks;

  /** 练与吃参数快照. */
  private PlanSettings settings;

  /** 开始执行的日期. */
  private LocalDate startDate;

  /** 执行状态. */
  private PlanStatus status;

  /** 结束日期；执行中为 null. */
  private LocalDate endDate;

  /**
   * 用户首次启用方案.
   *
   * @param userId 用户 id.
   * @param selection 选定的方案.
   * @param startDate 开始日期.
   * @return 未持久化的用户方案.
   */
  public static UserPlan start(Long userId, PlanSelection selection, LocalDate startDate) {
    UserPlan plan = new UserPlan(null, Objects.requireNonNull(userId, "userId"));
    plan.restart(selection, startDate);
    return plan;
  }

  /**
   * 仅含身份的构造，其余状态由 {@link #restart} 填充.
   *
   * @param id 主键.
   * @param userId 用户 id.
   */
  private UserPlan(Long id, Long userId) {
    this.id = id;
    this.userId = userId;
  }

  /**
   * 切换为新的方案并从指定日期重新开始.
   *
   * @param selection 选定的方案.
   * @param newStartDate 开始日期.
   */
  public void restart(PlanSelection selection, LocalDate newStartDate) {
    Objects.requireNonNull(selection, "selection");
    this.templateCode = selection.templateCode();
    this.name = selection.name();
    this.durationWeeks = selection.durationWeeks();
    this.settings = selection.settings();
    this.startDate = Objects.requireNonNull(newStartDate, "startDate");
    this.status = PlanStatus.ACTIVE;
    this.endDate = null;
  }

  /**
   * 结束方案.
   *
   * @param date 结束日期.
   */
  public void end(LocalDate date) {
    this.status = PlanStatus.ENDED;
    this.endDate = Objects.requireNonNull(date, "date");
  }

  /**
   * 判断是否执行中.
   *
   * @return 执行中返回 true.
   */
  public boolean isActive() {
    return status == PlanStatus.ACTIVE;
  }

  /**
   * 判断是否为自定义方案.
   *
   * @return 自定义方案返回 true.
   */
  public boolean isCustom() {
    return templateCode == null;
  }

  /**
   * 计算指定日期处于第几周，从开始日期起每 7 天一周，限制在 1 到周期周数之间.
   *
   * @param date 日期.
   * @return 第几周.
   */
  public int weekOn(LocalDate date) {
    long week = daysSinceStart(date) / WeeklySchedule.DAYS_PER_WEEK + 1;
    return Math.clamp(week, 1, durationWeeks);
  }

  /**
   * 判断到指定日期是否已走完整个周期.
   *
   * @param date 日期.
   * @return 已满周期返回 true.
   */
  public boolean isCompletedOn(LocalDate date) {
    return daysSinceStart(date) >= (long) durationWeeks * WeeklySchedule.DAYS_PER_WEEK;
  }

  /**
   * 计算开始日期到指定日期的天数.
   *
   * @param date 日期.
   * @return 天数；早于开始日期时为负数.
   */
  private long daysSinceStart(LocalDate date) {
    return ChronoUnit.DAYS.between(startDate, date);
  }
}
