package com.fitcraft.domain.plan;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.DecimalRange;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import lombok.Builder;

/**
 * 方案的练与吃参数：内置方案与自定义方案共用，是每日目标、安全把关与餐单装配的输入.
 *
 * <p>减脂目标的缺口与周降由用户设定并校验范围；维持、塑形、增肌目标一律改用目标的预设值（见 {@link PlanGoal}），保证这两项与目标一致.
 *
 * @param goal 方案目标.
 * @param dietStrategy 饮食策略.
 * @param deficitKcal 基础热量缺口，单位 kcal，负数表示盈余.
 * @param weeklyRateKg 期望每周减重，单位 kg，保留 2 位小数，负数表示增重.
 * @param sessionMinutes 单次训练时长，单位分钟.
 * @param schedule 每周训练排期.
 * @author wbh.
 * @since 2026/12/16 21:59:40.
 */
@Builder(toBuilder = true)
public record PlanSettings(
    PlanGoal goal,
    DietStrategy dietStrategy,
    int deficitKcal,
    BigDecimal weeklyRateKg,
    int sessionMinutes,
    WeeklySchedule schedule) {

  /** 减脂目标的基础热量缺口范围，单位 kcal，与原型滑杆一致. */
  static final DecimalRange FAT_LOSS_DEFICIT_RANGE = DecimalRange.of("150", "1100");

  /** 减脂目标的每周减重范围，单位 kg，与原型滑杆一致. */
  static final DecimalRange FAT_LOSS_WEEKLY_RATE_RANGE = DecimalRange.of("0.2", "1.5");

  /** 单次训练时长范围，单位分钟. */
  static final DecimalRange SESSION_MINUTES_RANGE = DecimalRange.of("15", "120");

  /** 每周减重的精度. */
  private static final int RATE_SCALE = 2;

  /** 尚未启用方案时占位的单次训练时长，单位分钟；全休排期下不参与任何计算. */
  private static final int PLACEHOLDER_SESSION_MINUTES = 40;

  /**
   * 校验必填与取值范围；非减脂目标改用预设缺口与周降，维持期固定每日均衡.
   *
   * @throws BusinessException 减脂缺口、周降或训练时长超出合理范围时.
   */
  public PlanSettings {
    Objects.requireNonNull(goal, "goal");
    Objects.requireNonNull(dietStrategy, "dietStrategy");
    Objects.requireNonNull(schedule, "schedule");
    if (goal == PlanGoal.MAINTAIN) {
      dietStrategy = DietStrategy.STEADY;
    }
    if (goal.isFatLoss()) {
      Objects.requireNonNull(weeklyRateKg, "weeklyRateKg");
      weeklyRateKg = weeklyRateKg.setScale(RATE_SCALE, RoundingMode.HALF_UP);
      checkRange(FAT_LOSS_DEFICIT_RANGE, BigDecimal.valueOf(deficitKcal), "热量缺口(kcal)");
      checkRange(FAT_LOSS_WEEKLY_RATE_RANGE, weeklyRateKg, "每周减重(kg)");
    } else {
      deficitKcal = goal.getPresetDeficitKcal();
      weeklyRateKg = goal.getPresetWeeklyRateKg();
    }
    checkRange(SESSION_MINUTES_RANGE, BigDecimal.valueOf(sessionMinutes), "单次训练时长(分钟)");
  }

  /**
   * 尚未启用方案时的默认参数：均衡控卡、减脂默认缺口、每天休息，与原型无方案时的口径一致.
   *
   * @return 默认参数.
   */
  public static PlanSettings withoutPlan() {
    return new PlanSettings(
        PlanGoal.FAT_LOSS,
        DietStrategy.BALANCED,
        PlanGoal.FAT_LOSS.getPresetDeficitKcal(),
        PlanGoal.FAT_LOSS.getPresetWeeklyRateKg(),
        PLACEHOLDER_SESSION_MINUTES,
        WeeklySchedule.restEveryDay());
  }

  /**
   * 校验取值落在范围内.
   *
   * @param range 合理范围.
   * @param value 取值.
   * @param fieldLabel 字段中文名称.
   */
  private static void checkRange(DecimalRange range, BigDecimal value, String fieldLabel) {
    range.check(value, PlanErrorCode.SETTINGS_OUT_OF_RANGE, fieldLabel);
  }
}
