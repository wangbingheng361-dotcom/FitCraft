package com.fitcraft.domain.plan;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * {@link UserPlan} 的启用、切换、结束与周次计算测试.
 *
 * @author wbh.
 * @since 2026/12/16 22:47:05.
 */
class UserPlanTest {

  /** 开始执行的日期（周一）. */
  private static final LocalDate START = LocalDate.of(2026, 12, 14);

  /** 启用自定义方案：没有来源编码，固定 4 周. */
  @Test
  void start_custom_isActiveWithoutTemplate() {
    UserPlan plan = UserPlan.start(7L, PlanSelection.custom(PlanFixtures.gentleCut()), START);

    assertThat(plan.isActive()).isTrue();
    assertThat(plan.isCustom()).isTrue();
    assertThat(plan.getName()).isEqualTo("我的自定义方案");
    assertThat(plan.getDurationWeeks()).isEqualTo(4);
  }

  /** 每满 7 天进入下一周，开始当天为第 1 周. */
  @Test
  void weekOn_everySevenDays_advancesWeek() {
    UserPlan plan = UserPlan.start(7L, PlanSelection.custom(PlanFixtures.gentleCut()), START);

    assertThat(plan.weekOn(START)).isEqualTo(1);
    assertThat(plan.weekOn(START.plusDays(6))).isEqualTo(1);
    assertThat(plan.weekOn(START.plusDays(7))).isEqualTo(2);
  }

  /** 周次限制在 1 到周期周数之间：开始前算第 1 周，超出周期算最后一周. */
  @Test
  void weekOn_outsidePeriod_clampsToRange() {
    UserPlan plan = UserPlan.start(7L, PlanSelection.custom(PlanFixtures.gentleCut()), START);

    assertThat(plan.weekOn(START.minusDays(3))).isEqualTo(1);
    assertThat(plan.weekOn(START.plusDays(40))).isEqualTo(4);
  }

  /** 满 28 天才算走完 4 周周期. */
  @Test
  void isCompletedOn_after28Days_true() {
    UserPlan plan = UserPlan.start(7L, PlanSelection.custom(PlanFixtures.gentleCut()), START);

    assertThat(plan.isCompletedOn(START.plusDays(27))).isFalse();
    assertThat(plan.isCompletedOn(START.plusDays(28))).isTrue();
  }

  /** 结束后再切换方案：重新开始执行并清空结束日期. */
  @Test
  void restart_afterEnd_becomesActiveAgain() {
    UserPlan plan = UserPlan.start(7L, PlanSelection.custom(PlanFixtures.gentleCut()), START);
    plan.end(START.plusDays(3));

    plan.restart(PlanSelection.custom(PlanFixtures.kneeSafe()), START.plusDays(5));

    assertThat(plan.isActive()).isTrue();
    assertThat(plan.getEndDate()).isNull();
    assertThat(plan.getStartDate()).isEqualTo(START.plusDays(5));
    assertThat(plan.getSettings()).isEqualTo(PlanFixtures.kneeSafe());
  }

  /** 结束方案后不再处于执行中. */
  @Test
  void end_activePlan_marksEnded() {
    UserPlan plan = UserPlan.start(7L, PlanSelection.custom(PlanFixtures.gentleCut()), START);

    plan.end(START.plusDays(3));

    assertThat(plan.getStatus()).isEqualTo(PlanStatus.ENDED);
    assertThat(plan.getEndDate()).isEqualTo(START.plusDays(3));
  }
}
