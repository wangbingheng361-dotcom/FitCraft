package com.fitcraft.infrastructure.persistence.plan;

import com.fitcraft.domain.plan.DietStrategy;
import com.fitcraft.domain.plan.PlanGoal;
import com.fitcraft.domain.plan.PlanStatus;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * user_plan 表映射；方案参数拍平为列.
 *
 * @author wbh.
 * @since 2026/12/16 22:58:20.
 */
@Getter
@Setter
@Table("user_plan")
public class UserPlanRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 用户 id，唯一键. */
  private Long userId;

  /** 来源内置方案编码，自定义方案为 null. */
  private String templateCode;

  /** 方案名称. */
  private String name;

  /** 周期周数. */
  private Integer durationWeeks;

  /** 方案目标. */
  private PlanGoal goal;

  /** 饮食策略. */
  private DietStrategy dietStrategy;

  /** 基础热量缺口，单位 kcal. */
  private Integer deficitKcal;

  /** 期望每周减重，单位 kg. */
  private BigDecimal weeklyRateKg;

  /** 单次训练时长，单位分钟. */
  private Integer sessionMinutes;

  /** 周一到周日的训练类型，逗号分隔的 WorkoutType 枚举名. */
  private String schedule;

  /** 开始执行日期. */
  private LocalDate startDate;

  /** 执行状态. */
  private PlanStatus status;

  /** 结束日期，执行中为 null. */
  private LocalDate endDate;
}
