package com.fitcraft.application.nutrition;

import com.fitcraft.application.plan.PlanAssembler;
import com.fitcraft.domain.nutrition.CheatMealRescue;
import com.fitcraft.domain.nutrition.DietAlert;
import com.fitcraft.domain.nutrition.DietEvaluation;
import com.fitcraft.domain.nutrition.DimensionScore;
import com.fitcraft.domain.nutrition.EatingOutGuide;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.nutrition.MealInspiration;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.nutrition.NutritionFacts;
import com.fitcraft.domain.nutrition.PortionUnit;
import com.fitcraft.domain.nutrition.SwapOption;
import com.fitcraft.domain.plan.MealBudget;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 饮食记录与饮食工具的对象转换：只搬运领域层算好的结果.
 *
 * @author wbh.
 * @since 2026/12/17 03:50:00.
 */
@Mapper(uses = PlanAssembler.class)
public interface DietAssembler {

  /**
   * 一天转周历条目.
   *
   * @param state 当天的计算结果.
   * @return 周历条目.
   */
  @Mapping(target = "dayOfWeek", expression = "java(state.date().getDayOfWeek())")
  @Mapping(target = "targetKcal", source = "targets.targetKcal")
  @Mapping(target = "energyKcal", source = "evaluation.totals.energyKcal")
  @Mapping(target = "score", source = "evaluation.score")
  @Mapping(target = "grade", source = "evaluation.grade.symbol")
  @Mapping(target = "status", expression = "java(state.evaluation().status())")
  DietDaySummaryVo toSummaryVo(DietDayState state);

  /**
   * 一天转饮食记录视图.
   *
   * @param state 当天的计算结果.
   * @return 饮食记录视图.
   */
  @Mapping(target = "dayOfWeek", expression = "java(state.date().getDayOfWeek())")
  @Mapping(target = "meals", expression = "java(toMealVos(state))")
  DietDayVo toDayVo(DietDayState state);

  /**
   * 四餐转视图，并带上按当日目标给出的每餐预算.
   *
   * @param state 当天的计算结果.
   * @return 四餐视图.
   */
  default List<DietMealVo> toMealVos(DietDayState state) {
    return state.meals().stream()
        .map(meal ->
            new DietMealVo(
                meal.slot(),
                meal.slot().getLabel(),
                meal.energyKcal(),
                state.targets().mealBudgets().stream()
                    .filter(budget -> budget.slot() == meal.slot())
                    .mapToInt(MealBudget::energyKcal)
                    .findFirst()
                    .orElse(0),
                toItemVos(meal.items())))
        .toList();
  }

  /**
   * 一份食材转视图.
   *
   * @param item 一份食材.
   * @return 食材视图.
   */
  @Mapping(target = "foodCode", source = "food.code")
  @Mapping(target = "foodName", source = "food.name")
  @Mapping(target = "category", source = "food.category")
  @Mapping(target = "handPortion", expression = "java(item.handPortion())")
  @Mapping(target = "portionUnit", source = "food.portionUnit")
  @Mapping(target = "highGi", expression = "java(item.isHighGi())")
  @Mapping(target = "warning", source = "food.warning")
  @Mapping(target = "warningLabel", source = "food.warning.label")
  DietItemVo toItemVo(MealItem item);

  /**
   * 批量转食材视图.
   *
   * @param items 食材.
   * @return 食材视图.
   */
  List<DietItemVo> toItemVos(List<MealItem> items);

  /**
   * 份量单位转视图，附带由领域模型算出的份数范围.
   *
   * @param unit 份量单位.
   * @return 份量单位视图.
   */
  default PortionUnitVo toUnitVo(PortionUnit unit) {
    return new PortionUnitVo(unit.name(), unit.grams(), unit.minUnits(), unit.maxUnits());
  }

  /**
   * 营养成分转视图，三大营养素拍平.
   *
   * @param facts 营养成分.
   * @return 营养视图.
   */
  @Mapping(target = "proteinG", source = "macros.proteinG")
  @Mapping(target = "carbsG", source = "macros.carbsG")
  @Mapping(target = "fatG", source = "macros.fatG")
  NutritionVo toNutritionVo(NutritionFacts facts);

  /**
   * 评分结果转视图.
   *
   * @param evaluation 评分结果.
   * @return 评分视图.
   */
  @Mapping(target = "grade", source = "grade.symbol")
  @Mapping(target = "gradeLabel", source = "grade.label")
  @Mapping(target = "status", expression = "java(evaluation.status())")
  DietEvaluationVo toEvaluationVo(DietEvaluation evaluation);

  /**
   * 维度得分转视图.
   *
   * @param score 维度得分.
   * @return 维度得分视图.
   */
  @Mapping(target = "label", source = "dimension.label")
  @Mapping(target = "maxScore", source = "dimension.maxScore")
  DimensionScoreVo toDimensionVo(DimensionScore score);

  /**
   * 把关提醒转视图，带上级别与一键修正方式.
   *
   * @param alert 把关提醒.
   * @return 提醒视图.
   */
  @Mapping(target = "level", source = "code.level")
  @Mapping(target = "fixLabel", source = "code.fixLabel")
  @Mapping(target = "fixAction", source = "code.fixAction")
  DietAlertVo toAlertVo(DietAlert alert);

  /**
   * 换菜候选转视图.
   *
   * @param option 换菜候选.
   * @return 候选视图.
   */
  @Mapping(target = "foodCode", source = "food.code")
  @Mapping(target = "foodName", source = "food.name")
  @Mapping(target = "handPortion", expression = "java(option.handPortion())")
  @Mapping(target = "custom", source = "food.custom")
  SwapOptionVo toSwapVo(SwapOption option);

  /**
   * 批量转换菜候选视图.
   *
   * @param options 换菜候选.
   * @return 候选视图.
   */
  List<SwapOptionVo> toSwapVos(List<SwapOption> options);

  /**
   * 餐食灵感转视图.
   *
   * @param inspiration 餐食灵感.
   * @param meal 灵感解析出的一餐.
   * @return 灵感视图.
   */
  @Mapping(target = "code", source = "inspiration.code")
  @Mapping(target = "slot", source = "inspiration.slot")
  @Mapping(target = "slotLabel", source = "inspiration.slot.label")
  @Mapping(target = "scene", source = "inspiration.scene")
  @Mapping(target = "title", source = "inspiration.title")
  @Mapping(target = "energyKcal", expression = "java(meal.energyKcal())")
  @Mapping(target = "items", source = "meal.items")
  MealInspirationVo toInspirationVo(MealInspiration inspiration, Meal meal);

  /**
   * 外食指南转视图.
   *
   * @param guide 外食指南.
   * @return 指南视图.
   */
  EatingOutGuideVo toGuideVo(EatingOutGuide guide);

  /**
   * 批量转外食指南视图.
   *
   * @param guides 外食指南.
   * @return 指南视图.
   */
  List<EatingOutGuideVo> toGuideVos(List<EatingOutGuide> guides);

  /**
   * 大餐对冲建议转视图.
   *
   * @param rescue 对冲建议.
   * @return 对冲视图.
   */
  @Mapping(target = "reassurance", expression = "java(rescue.reassurance())")
  @Mapping(target = "steps", expression = "java(rescue.steps())")
  CheatMealRescueVo toRescueVo(CheatMealRescue rescue);
}
