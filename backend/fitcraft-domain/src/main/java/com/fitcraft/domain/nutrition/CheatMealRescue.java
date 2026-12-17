package com.fitcraft.domain.nutrition;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 大餐后的 48 小时温和对冲建议，口径与原型 {@code engine.js#calcCheatMealRescue} 一致.
 *
 * <p>超出热量限制在 150~2000 kcal；折合脂肪按 7700 kcal/kg；未来两天每天少吃超出部分的 27.5%（不超过 220 kcal）；餐后快走时长为超出热量的
 * 5%（15~45 分钟）.
 *
 * @param excessKcal 计入的超出热量，单位 kcal.
 * @param fatEquivGrams 理论上折合的脂肪，单位 g.
 * @param perDayTrimKcal 未来两天每天少吃的热量，单位 kcal.
 * @param walkMinutes 未来两天每天餐后快走的分钟数.
 * @author wbh.
 * @since 2026/12/17 02:30:00.
 */
public record CheatMealRescue(
    int excessKcal, int fatEquivGrams, int perDayTrimKcal, int walkMinutes) {

  /** 计入的超出热量下限，单位 kcal. */
  private static final int MIN_EXCESS_KCAL = 150;

  /** 计入的超出热量上限，单位 kcal. */
  private static final int MAX_EXCESS_KCAL = 2000;

  /** 每天少吃热量的上限，单位 kcal. */
  private static final int MAX_TRIM_KCAL = 220;

  /** 快走时长下限，单位分钟. */
  private static final int MIN_WALK_MINUTES = 15;

  /** 快走时长上限，单位分钟. */
  private static final int MAX_WALK_MINUTES = 45;

  /**
   * 按超出热量计算对冲建议.
   *
   * @param excessKcal 估算的超出热量，单位 kcal.
   * @return 对冲建议.
   */
  public static CheatMealRescue forExcess(int excessKcal) {
    int excess = Math.clamp(excessKcal, MIN_EXCESS_KCAL, MAX_EXCESS_KCAL);
    BigDecimal value = BigDecimal.valueOf(excess);
    int fatGrams =
        value
            .multiply(BigDecimal.TEN)
            .divide(BigDecimal.valueOf(77), 0, RoundingMode.HALF_UP)
            .intValueExact();
    int trim =
        Math.min(
            MAX_TRIM_KCAL,
            value
                .multiply(new BigDecimal("0.275"))
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact());
    int walk =
        Math.clamp(
            value
                .multiply(new BigDecimal("0.05"))
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact(),
            MIN_WALK_MINUTES,
            MAX_WALK_MINUTES);
    return new CheatMealRescue(excess, fatGrams, trim, walk);
  }

  /**
   * 安抚说明：超出的热量折合的脂肪很少，次日体重上涨多半是储水.
   *
   * @return 说明文本.
   */
  public String reassurance() {
    return "超出 "
        + excessKcal
        + " kcal 理论仅折合 "
        + fatEquivGrams
        + "g 脂肪。明早秤上若上涨 1kg，80% 为高钠与糖原储水，2~3 天自然回落。";
  }

  /**
   * 对冲步骤.
   *
   * @return 三个步骤，按执行顺序排列.
   */
  public List<String> steps() {
    return List.of(
        "未来 2 天每天温和微调 -" + perDayTrimKcal + " kcal（约少半碗主食），绝不绝食",
        "明后两天餐后各快走 " + walkMinutes + " 分钟",
        "明日饮水 +500ml，晚餐选菠菜/芦笋/黄瓜高钾排水肿");
  }
}
