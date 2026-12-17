package com.fitcraft.domain.nutrition;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 饮食评分与把关领域服务，口径与原型 {@code engine.js#evaluateDiet} 一致：满分 100，其中热量 30、蛋白 25、碳脂 20、纤维 15、洁净
 * 10，并按原型的检查顺序给出红、黄、绿提醒.
 *
 * <p>无状态纯计算，由启动模块注册为单例 Bean.
 *
 * @author wbh.
 * @since 2026/12/17 02:22:00.
 */
public final class DietEvaluator {

  /** 总分下限（有食材时）. */
  private static final int MIN_SCORE = 10;

  /** 总分上限. */
  private static final int MAX_SCORE = 100;

  /** 超出目标多少 kcal 算超预算. */
  private static final int OVER_BUDGET_MARGIN_KCAL = 250;

  /** 脂肪最低克数. */
  private static final int MIN_FAT_G = 30;

  /** 碳水最低克数. */
  private static final int MIN_CARBS_G = 55;

  /** 全天热量达到多少才检查脂肪与碳水是否过低. */
  private static final int MACRO_CHECK_MIN_KCAL = 700;

  /** 全天热量达到多少才检查膳食纤维. */
  private static final int FIBER_CHECK_MIN_KCAL = 800;

  /** 钠提醒线，超过时提醒“钠偏高”，单位 mg；推荐餐单装配也以此为界改用低钠版模板. */
  public static final int SODIUM_ALERT_MG = 2200;

  /** 钠重扣分线，单位 mg. */
  private static final int SODIUM_HIGH_MG = 2300;

  /** 钠轻扣分线，单位 mg. */
  private static final int SODIUM_MODERATE_MG = 1800;

  /** 高 GI 热量占比提醒线，单位 %. */
  private static final int HIGH_GI_ALERT_PERCENT = 22;

  /** 脂肪上限相对目标的倍数. */
  private static final BigDecimal FAT_UPPER_FACTOR = new BigDecimal("1.45");

  /** 蛋白提醒线：目标的 82%. */
  private static final BigDecimal PROTEIN_ALERT_FACTOR = new BigDecimal("0.82");

  /** 膳食纤维提醒线：目标的 62%. */
  private static final BigDecimal FIBER_ALERT_FACTOR = new BigDecimal("0.62");

  /** 膳食纤维比例分的满分. */
  private static final int FIBER_RATIO_MAX = 12;

  /**
   * 评价一天的饮食.
   *
   * @param meals 当天的各餐.
   * @param targets 当天目标.
   * @return 评分结果.
   */
  public DietEvaluation evaluate(List<Meal> meals, DietTargets targets) {
    List<MealItem> items = meals.stream().flatMap(meal -> meal.items().stream()).toList();
    NutritionFacts totals = NutritionFacts.sum(items.stream().map(MealItem::nutrition).toList());
    int uniqueFoods = (int) items.stream().map(item -> item.food().getCode()).distinct().count();
    if (items.isEmpty()) {
      return emptyDay(totals, targets);
    }
    Intake intake =
        new Intake(
            totals,
            items.stream()
                .filter(MealItem::isHighGi)
                .mapToInt(item -> item.nutrition().energyKcal())
                .sum(),
            (int) items.stream().filter(item -> item.food().isIndulgence()).count(),
            uniqueFoods);
    List<DimensionScore> dimensions =
        List.of(
            new DimensionScore(DietDimension.CALORIE, calorieScore(totals.energyKcal(), targets)),
            new DimensionScore(DietDimension.PROTEIN, proteinScore(intake, targets)),
            new DimensionScore(DietDimension.BALANCE, balanceScore(intake, targets)),
            new DimensionScore(DietDimension.FIBER, fiberScore(intake, targets)),
            new DimensionScore(DietDimension.CLEAN, cleanScore(intake)));
    int score =
        Math.clamp(dimensions.stream().mapToInt(DimensionScore::score).sum(), MIN_SCORE, MAX_SCORE);
    List<DietAlert> alerts = new ArrayList<>(redAlerts(intake, targets));
    alerts.addAll(amberAlerts(intake, targets));
    if (alerts.isEmpty()) {
      alerts.add(
          DietAlert.of(
              DietAlertCode.ALL_GOOD,
              "营养把关通过",
              "符合" + targets.dietTag() + "目标 · 食材 " + uniqueFoods + " 种"));
    }
    return new DietEvaluation(totals, score, DietGrade.of(score), dimensions, alerts, uniqueFoods);
  }

  /**
   * 还没有添加食材时的结果：不评分，只提示推荐预算.
   *
   * @param totals 全零的营养合计.
   * @param targets 当天目标.
   * @return 评分结果.
   */
  private static DietEvaluation emptyDay(NutritionFacts totals, DietTargets targets) {
    List<DimensionScore> dimensions =
        Arrays.stream(DietDimension.values())
            .map(dimension -> new DimensionScore(dimension, 0))
            .toList();
    DietAlert alert =
        DietAlert.of(
            DietAlertCode.EMPTY_DAY,
            "该日尚未添加食材",
            "推荐预算 " + targets.targetKcal() + " kcal，蛋白 " + targets.proteinG() + "g");
    return new DietEvaluation(totals, 0, DietGrade.PENDING, dimensions, List.of(alert), 0);
  }

  /**
   * 热量分：低于安全下限时按差距递减（最低 4 分），否则按偏离目标的比例分档.
   *
   * @param kcal 全天热量.
   * @param targets 当天目标.
   * @return 0~30 分.
   */
  private static int calorieScore(int kcal, DietTargets targets) {
    if (kcal < targets.safeMinKcal()) {
      // 原型为 Math.round(16 - 差距 / 50)，等价于 floor((825 - 差距) / 50)
      return Math.max(4, Math.floorDiv(825 - (targets.safeMinKcal() - kcal), 50));
    }
    int diffTimes100 = Math.abs(kcal - targets.targetKcal()) * 100;
    int base = Math.max(1, targets.targetKcal());
    if (diffTimes100 <= 9 * base) {
      return 30;
    }
    if (diffTimes100 <= 17 * base) {
      return 24;
    }
    return diffTimes100 <= 28 * base ? 15 : 8;
  }

  /**
   * 蛋白分：达到目标的 88%~140% 满分，再按比例分档.
   *
   * @param intake 当天摄入.
   * @param targets 当天目标.
   * @return 6~25 分.
   */
  private static int proteinScore(Intake intake, DietTargets targets) {
    BigDecimal protein = intake.totals().macros().proteinG();
    BigDecimal base = BigDecimal.valueOf(Math.max(1, targets.proteinG()));
    if (atLeast(protein, base, "0.88")
        && protein.compareTo(base.multiply(new BigDecimal("1.4"))) <= 0) {
      return 25;
    }
    if (atLeast(protein, base, "0.72")) {
      return 19;
    }
    return atLeast(protein, base, "0.55") ? 12 : 6;
  }

  /**
   * 碳脂分：脂肪过低或过高、碳水过低、高 GI 占比偏高各自扣分，最低 4 分.
   *
   * @param intake 当天摄入.
   * @param targets 当天目标.
   * @return 4~20 分.
   */
  private static int balanceScore(Intake intake, DietTargets targets) {
    Macronutrients macros = intake.totals().macros();
    int score = 20;
    BigDecimal fatUpper = BigDecimal.valueOf(targets.fatG()).multiply(FAT_UPPER_FACTOR);
    if (macros.fatG().compareTo(BigDecimal.valueOf(MIN_FAT_G)) < 0
        || macros.fatG().compareTo(fatUpper) > 0) {
      score -= 6;
    }
    if (macros.carbsG().compareTo(BigDecimal.valueOf(MIN_CARBS_G)) < 0) {
      score -= 7;
    }
    int highGiTimes100 = intake.highGiKcal() * 100;
    int kcal = intake.totals().energyKcal();
    if (highGiTimes100 > 25 * kcal) {
      score -= 6;
    } else if (highGiTimes100 > 15 * kcal) {
      score -= 3;
    }
    return Math.max(4, score);
  }

  /**
   * 纤维分：纤维达标比例最多 12 分，再按食材种数加 1~3 分.
   *
   * @param intake 当天摄入.
   * @param targets 当天目标.
   * @return 1~15 分.
   */
  private static int fiberScore(Intake intake, DietTargets targets) {
    int ratioScore =
        intake
            .totals()
            .fiberG()
            .multiply(BigDecimal.valueOf(FIBER_RATIO_MAX))
            .divide(BigDecimal.valueOf(Math.max(1, targets.fiberG())), 0, RoundingMode.HALF_UP)
            .intValueExact();
    int varietyBonus = intake.uniqueFoods() >= 7 ? 3 : intake.uniqueFoods() >= 5 ? 2 : 1;
    return Math.min(
        DietDimension.FIBER.getMaxScore(), Math.min(FIBER_RATIO_MAX, ratioScore) + varietyBonus);
  }

  /**
   * 洁净分：钠偏高扣 2~4 分，每份放纵食物扣 4 分（最多扣 6 分），最低 1 分.
   *
   * @param intake 当天摄入.
   * @return 1~10 分.
   */
  private static int cleanScore(Intake intake) {
    int sodium = intake.totals().sodiumMg();
    int score = 10;
    if (sodium > SODIUM_HIGH_MG) {
      score -= 4;
    } else if (sodium > SODIUM_MODERATE_MG) {
      score -= 2;
    }
    if (intake.indulgeCount() > 0) {
      score -= Math.min(6, intake.indulgeCount() * 4);
    }
    return Math.max(1, score);
  }

  /**
   * 红色提醒：低于安全下限、超预算、脂肪过低、碳水过低.
   *
   * @param intake 当天摄入.
   * @param targets 当天目标.
   * @return 提醒，按检查顺序排列.
   */
  private static List<DietAlert> redAlerts(Intake intake, DietTargets targets) {
    List<DietAlert> alerts = new ArrayList<>();
    NutritionFacts totals = intake.totals();
    int kcal = totals.energyKcal();
    if (kcal < targets.safeMinKcal()) {
      alerts.add(
          DietAlert.of(
              DietAlertCode.BELOW_BMR,
              "低于基础代谢底线 " + (targets.safeMinKcal() - kcal) + " kcal",
              "最低需 " + targets.safeMinKcal() + " kcal，避免掉肌肉与代谢下降"));
    }
    if (kcal > targets.targetKcal() + OVER_BUDGET_MARGIN_KCAL) {
      int over = kcal - targets.targetKcal();
      alerts.add(
          new DietAlert(
              DietAlertCode.OVER_BUDGET, "超出该日预算 " + over + " kcal", "可删减高热项，或启用 48 小时温和对冲", over));
    }
    BigDecimal fat = totals.macros().fatG();
    if (fat.compareTo(BigDecimal.valueOf(MIN_FAT_G)) < 0 && kcal >= MACRO_CHECK_MIN_KCAL) {
      alerts.add(
          DietAlert.of(
              DietAlertCode.LOW_FAT,
              "脂肪偏低 (" + plain(fat) + "g < " + MIN_FAT_G + "g)",
              "影响激素与精力，建议补充优质油脂"));
    }
    BigDecimal carbs = totals.macros().carbsG();
    if (carbs.compareTo(BigDecimal.valueOf(MIN_CARBS_G)) < 0 && kcal >= MACRO_CHECK_MIN_KCAL) {
      alerts.add(
          DietAlert.of(
              DietAlertCode.EXTREME_LOW_CARB, "碳水过低 (" + plain(carbs) + "g)", "易训练无力，建议补一份慢碳主食"));
    }
    return alerts;
  }

  /**
   * 黄色提醒：蛋白缺口、放纵食物、纤维不足、高 GI 偏多、钠偏高.
   *
   * @param intake 当天摄入.
   * @param targets 当天目标.
   * @return 提醒，按检查顺序排列.
   */
  private static List<DietAlert> amberAlerts(Intake intake, DietTargets targets) {
    List<DietAlert> alerts = new ArrayList<>();
    NutritionFacts totals = intake.totals();
    BigDecimal protein = totals.macros().proteinG();
    BigDecimal targetProtein = BigDecimal.valueOf(targets.proteinG());
    if (protein.compareTo(targetProtein.multiply(PROTEIN_ALERT_FACTOR)) < 0) {
      int gap = targetProtein.subtract(protein).setScale(0, RoundingMode.HALF_UP).intValueExact();
      alerts.add(
          DietAlert.of(
              DietAlertCode.LOW_PROTEIN,
              "蛋白缺口 " + gap + "g",
              "目标 " + targets.proteinG() + "g，防肌肉流失"));
    }
    if (intake.indulgeCount() > 0) {
      alerts.add(DietAlert.of(DietAlertCode.INDULGE_DETECTED, "含高糖/高油食物", "建议配绿叶菜控糖并多喝温水"));
    }
    BigDecimal fiberLine = BigDecimal.valueOf(targets.fiberG()).multiply(FIBER_ALERT_FACTOR);
    if (totals.fiberG().compareTo(fiberLine) < 0 && totals.energyKcal() >= FIBER_CHECK_MIN_KCAL) {
      alerts.add(
          DietAlert.of(
              DietAlertCode.LOW_FIBER,
              "膳食纤维不足 (" + plain(totals.fiberG()) + "g)",
              "目标 " + targets.fiberG() + "g，增加蔬菜延长饱腹"));
    }
    if (intake.highGiKcal() * 100 > HIGH_GI_ALERT_PERCENT * totals.energyKcal()) {
      alerts.add(DietAlert.of(DietAlertCode.HIGH_GI, "高GI碳水占比偏高", "可将精制主食点击「换」为糙米或紫薯"));
    }
    if (totals.sodiumMg() > SODIUM_ALERT_MG) {
      alerts.add(
          DietAlert.of(
              DietAlertCode.HIGH_SODIUM, "钠偏高 (" + totals.sodiumMg() + "mg)", "次日可能短时储水，多喝水补钾即可"));
    }
    return alerts;
  }

  /**
   * 判断数值是否达到基准的某个比例.
   *
   * @param value 数值.
   * @param base 基准.
   * @param factor 比例.
   * @return 达到时返回 true.
   */
  private static boolean atLeast(BigDecimal value, BigDecimal base, String factor) {
    return value.compareTo(base.multiply(new BigDecimal(factor))) >= 0;
  }

  /**
   * 去掉末尾的 0 输出克数，与原型的展示一致（30.0 显示为 30）.
   *
   * @param grams 克数.
   * @return 文本.
   */
  private static String plain(BigDecimal grams) {
    return grams.stripTrailingZeros().toPlainString();
  }

  /**
   * 一天的摄入汇总.
   *
   * @param totals 营养合计.
   * @param highGiKcal 高 GI 食材的热量，单位 kcal.
   * @param indulgeCount 放纵食物的份数.
   * @param uniqueFoods 食材种数.
   * @author wbh.
   * @since 2026/12/17 02:22:00.
   */
  private record Intake(NutritionFacts totals, int highGiKcal, int indulgeCount, int uniqueFoods) {}
}
