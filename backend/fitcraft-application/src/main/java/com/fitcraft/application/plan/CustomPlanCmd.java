package com.fitcraft.application.plan;

import com.fitcraft.domain.plan.DietStrategy;
import com.fitcraft.domain.plan.PlanGoal;
import com.fitcraft.domain.training.WorkoutType;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 自定义方案参数，用于安全把关与启用；只校验必填，取值范围与 7 天排期由领域层校验.
 *
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomPlanCmd {

  /** 方案目标. */
  @NotNull(message = "方案目标不能为空")
  private PlanGoal goal;

  /** 饮食策略. */
  @NotNull(message = "饮食策略不能为空")
  private DietStrategy dietStrategy;

  /** 基础热量缺口，单位 kcal；非减脂目标时以目标预设值为准. */
  @NotNull(message = "热量缺口不能为空")
  private Integer deficitKcal;

  /** 期望每周减重，单位 kg；非减脂目标时以目标预设值为准. */
  @NotNull(message = "每周减重不能为空")
  private BigDecimal weeklyRateKg;

  /** 单次训练时长，单位分钟. */
  @NotNull(message = "单次训练时长不能为空")
  private Integer sessionMinutes;

  /** 周一到周日的训练类型，共 7 项. */
  @NotNull(message = "每周排期不能为空")
  private List<WorkoutType> schedule;
}
