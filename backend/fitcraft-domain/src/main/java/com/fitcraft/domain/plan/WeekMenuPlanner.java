package com.fitcraft.domain.plan;

import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.MealSlot;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 一周餐单装配领域服务：按方案为周一到周日各选一份餐单模板，并按当天目标热量等比缩放克重.
 *
 * <p>口径与原型 {@code engine.js#buildWeekMealsForPlan} 一致. 无状态纯计算，由启动模块注册为单例 Bean.
 *
 * @author wbh.
 * @since 2026/12/16 22:20:45.
 */
public final class WeekMenuPlanner {

  /** 非轻断食、非增肌方案的训练日模板轮换. */
  private static final List<MealTemplateKind> TRAINING_ROTATION =
      List.of(MealTemplateKind.TRAIN_A, MealTemplateKind.TRAIN_B, MealTemplateKind.TRAIN_C);

  /** 非轻断食、非增肌方案的休息日模板轮换. */
  private static final List<MealTemplateKind> REST_ROTATION =
      List.of(MealTemplateKind.REST_A, MealTemplateKind.REST_B);

  /** 克重缩放比例下限. */
  private static final BigDecimal MIN_SCALE = new BigDecimal("0.75");

  /** 克重缩放比例上限. */
  private static final BigDecimal MAX_SCALE = new BigDecimal("1.45");

  /** 缩放比例的精度. */
  private static final int SCALE_PRECISION = 6;

  /** 每 100g 能量低于此值的食材（如黑咖啡）不缩放，单位 kcal. */
  private static final int UNSCALED_BELOW_KCAL_PER_100G = 15;

  /** 缩放后克重取整的步长，单位 g. */
  private static final BigDecimal GRAM_STEP = BigDecimal.TEN;

  /** 缩放后克重下限，单位 g. */
  private static final int MIN_GRAMS = 10;

  /** 缩放后克重上限，单位 g. */
  private static final int MAX_GRAMS = 450;

  /** 营养成分的基准克重. */
  private static final BigDecimal BASE_GRAMS = BigDecimal.valueOf(100);

  /** 每日目标计算. */
  private final DayTargetCalculator dayTargetCalculator;

  /**
   * 注入每日目标计算.
   *
   * @param dayTargetCalculator 每日目标计算.
   */
  public WeekMenuPlanner(DayTargetCalculator dayTargetCalculator) {
    this.dayTargetCalculator = Objects.requireNonNull(dayTargetCalculator, "dayTargetCalculator");
  }

  /**
   * 装配一周餐单.
   *
   * @param settings 方案参数.
   * @param body 身体状况.
   * @param templates 全部餐单模板.
   * @param foodsByCode 模板用到的食材，按编码索引.
   * @return 一周餐单.
   * @throws IllegalStateException 模板或食材数据缺失时（参考数据不完整，属于系统问题）.
   */
  public WeekMenu plan(
      PlanSettings settings,
      BodySnapshot body,
      List<MealTemplate> templates,
      Map<String, Food> foodsByCode) {
    Map<MealTemplateKind, MealTemplate> templatesByKind =
        templates.stream().collect(Collectors.toMap(MealTemplate::kind, Function.identity()));
    List<DayMenu> days = new ArrayList<>(WeeklySchedule.DAYS_PER_WEEK);
    for (DayOfWeek day : DayOfWeek.values()) {
      DayTargets targets = dayTargetCalculator.calculate(body, settings, DayCondition.planned(day));
      MealTemplateKind kind = templateFor(settings, day, targets.trainingDay());
      MealTemplate template = templatesByKind.get(kind);
      if (template == null) {
        throw new IllegalStateException("缺少餐单模板: " + kind);
      }
      days.add(
          new DayMenu(targets, kind, scaledMeals(template, targets.targetKcal(), foodsByCode)));
    }
    return new WeekMenu(days);
  }

  /**
   * 选择当天的模板：轻断食固定用轻断食日；增肌训练日用增肌日、休息日用训练日 B；其余按星期轮换.
   *
   * @param settings 方案参数.
   * @param day 星期几.
   * @param trainingDay 是否训练日.
   * @return 模板种类.
   */
  private static MealTemplateKind templateFor(
      PlanSettings settings, DayOfWeek day, boolean trainingDay) {
    if (settings.dietStrategy() == DietStrategy.FASTING_16_8) {
      return MealTemplateKind.FASTING_DAY;
    }
    if (settings.goal() == PlanGoal.MUSCLE_GAIN) {
      return trainingDay ? MealTemplateKind.BULK_DAY : MealTemplateKind.TRAIN_B;
    }
    int index = day.getValue() - 1;
    return trainingDay
        ? TRAINING_ROTATION.get(index % TRAINING_ROTATION.size())
        : REST_ROTATION.get(index % REST_ROTATION.size());
  }

  /**
   * 按目标热量与模板热量之比缩放克重，比例限制在 0.75~1.45 之间.
   *
   * @param template 餐单模板.
   * @param targetKcal 当天目标热量，单位 kcal.
   * @param foodsByCode 食材索引.
   * @return 四餐，按餐次顺序排列.
   */
  private static List<PlannedMeal> scaledMeals(
      MealTemplate template, int targetKcal, Map<String, Food> foodsByCode) {
    BigDecimal templateKcal =
        template.items().stream()
            .map(item -> rawKcal(foodOf(item, foodsByCode), item.grams()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal scale = BigDecimal.ONE;
    if (templateKcal.signum() > 0) {
      scale =
          BigDecimal.valueOf(targetKcal)
              .divide(templateKcal, SCALE_PRECISION, RoundingMode.HALF_UP)
              .max(MIN_SCALE)
              .min(MAX_SCALE);
    }
    BigDecimal finalScale = scale;
    return Arrays.stream(MealSlot.values())
        .map(slot -> new PlannedMeal(slot, scaledItems(template, slot, finalScale, foodsByCode)))
        .toList();
  }

  /**
   * 缩放某一餐的食材.
   *
   * @param template 餐单模板.
   * @param slot 餐次.
   * @param scale 缩放比例.
   * @param foodsByCode 食材索引.
   * @return 本餐食材.
   */
  private static List<PlannedItem> scaledItems(
      MealTemplate template, MealSlot slot, BigDecimal scale, Map<String, Food> foodsByCode) {
    return template.items().stream()
        .filter(item -> item.slot() == slot)
        .map(item -> {
          Food food = foodOf(item, foodsByCode);
          return PlannedItem.of(food, scaledGrams(food, item.grams(), scale));
        })
        .toList();
  }

  /**
   * 缩放单份克重：按 10g 取整并限制在 10~450g；零卡饮品保持原克重.
   *
   * @param food 食材.
   * @param grams 模板克重，单位 g.
   * @param scale 缩放比例.
   * @return 缩放后的克重，单位 g.
   */
  private static int scaledGrams(Food food, int grams, BigDecimal scale) {
    if (food.getNutritionPer100g().energyKcal() < UNSCALED_BELOW_KCAL_PER_100G) {
      return grams;
    }
    int scaled =
        BigDecimal.valueOf(grams)
            .multiply(scale)
            .divide(GRAM_STEP, 0, RoundingMode.HALF_UP)
            .multiply(GRAM_STEP)
            .intValueExact();
    return Math.clamp(scaled, MIN_GRAMS, MAX_GRAMS);
  }

  /**
   * 计算未取整的单份热量，用于求模板总热量.
   *
   * @param food 食材.
   * @param grams 克重，单位 g.
   * @return 热量，单位 kcal.
   */
  private static BigDecimal rawKcal(Food food, int grams) {
    return BigDecimal.valueOf((long) food.getNutritionPer100g().energyKcal() * grams)
        .divide(BASE_GRAMS);
  }

  /**
   * 取出模板食材对应的食材.
   *
   * @param item 模板食材.
   * @param foodsByCode 食材索引.
   * @return 食材.
   * @throws IllegalStateException 模板引用的食材不存在时.
   */
  private static Food foodOf(MealTemplateItem item, Map<String, Food> foodsByCode) {
    Food food = foodsByCode.get(item.foodCode());
    if (food == null) {
      throw new IllegalStateException("餐单模板引用了不存在的食材: " + item.foodCode());
    }
    return food;
  }
}
