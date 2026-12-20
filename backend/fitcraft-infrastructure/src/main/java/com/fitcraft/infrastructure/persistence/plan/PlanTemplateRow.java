package com.fitcraft.infrastructure.persistence.plan;

import com.fitcraft.domain.plan.DietStrategy;
import com.fitcraft.domain.plan.Intensity;
import com.fitcraft.domain.plan.PlanGoal;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * plan_template 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/16 22:58:20.
 */
@Getter
@Setter
@Table("plan_template")
public class PlanTemplateRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 方案编码，唯一键. */
  private String code;

  /** 方案名称. */
  private String name;

  /** 卡片角标. */
  private String tag;

  /** 适合人群. */
  private String suitableFor;

  /** 方案简介. */
  private String summary;

  /** 训练器材与场地. */
  private String equipment;

  /** 日常饮食建议. */
  private String nutritionTip;

  /** 训练强度. */
  private Intensity intensity;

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

  /** 运营排序. */
  private Integer sortOrder;

  /** 是否上架. */
  private Boolean enabled;
}
