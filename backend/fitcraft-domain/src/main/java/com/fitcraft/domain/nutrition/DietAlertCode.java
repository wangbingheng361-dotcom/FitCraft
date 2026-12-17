package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.BusinessException;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 饮食把关提醒，连同级别与一键修正的参数，口径与原型 {@code engine.js#evaluateDiet} 一致.
 *
 * <p>一键修正见 {@link DietFixAction}：往某一餐追加食材，或打开大餐对冲. 追加的份量由 {@link DietFixCalculator} 决定：
 * 低于安全下限按缺口折算，其余用这里的固定份量.
 *
 * @author wbh.
 * @since 2026/12/17 02:16:00.
 */
@Getter
@AllArgsConstructor
public enum DietAlertCode {
  /** 当天还没有添加食材. */
  EMPTY_DAY(DietAlertLevel.INFO, null, null, List.of(), null),
  /** 低于安全热量下限：加餐依次补全麦吐司、希腊酸奶和坚果，按缺口折算，最多补这里的份量. */
  BELOW_BMR(
      DietAlertLevel.RED,
      "补足加餐",
      MealSlot.SNACK,
      List.of(
          new FoodPortion("whole_wheat_bread", 70),
          new FoodPortion("greek_yogurt", 150),
          new FoodPortion("mixed_nuts", 15)),
      DietFixAction.ADD_FOODS),
  /** 超出目标热量 250 kcal 以上：打开大餐对冲. */
  OVER_BUDGET(DietAlertLevel.RED, "对冲微调", null, List.of(), DietFixAction.OPEN_RESCUE),
  /** 脂肪低于 30g. */
  LOW_FAT(
      DietAlertLevel.RED,
      "+坚果20g",
      MealSlot.SNACK,
      List.of(new FoodPortion("mixed_nuts", 20)),
      DietFixAction.ADD_FOODS),
  /** 碳水低于 55g. */
  EXTREME_LOW_CARB(
      DietAlertLevel.RED,
      "+紫薯150g",
      MealSlot.LUNCH,
      List.of(new FoodPortion("purple_potato", 150)),
      DietFixAction.ADD_FOODS),
  /** 蛋白质低于目标的 82%. */
  LOW_PROTEIN(
      DietAlertLevel.AMBER,
      "+虾仁150g",
      MealSlot.DINNER,
      List.of(new FoodPortion("shrimp", 150)),
      DietFixAction.ADD_FOODS),
  /** 含放纵食物. */
  INDULGE_DETECTED(
      DietAlertLevel.AMBER,
      "+西兰花150g",
      MealSlot.DINNER,
      List.of(new FoodPortion("broccoli", 150)),
      DietFixAction.ADD_FOODS),
  /** 膳食纤维低于目标的 62%. */
  LOW_FIBER(
      DietAlertLevel.AMBER,
      "+杂菌150g",
      MealSlot.LUNCH,
      List.of(new FoodPortion("mushrooms", 150)),
      DietFixAction.ADD_FOODS),
  /** 高 GI 食材热量占比超过 22%. */
  HIGH_GI(DietAlertLevel.AMBER, null, null, List.of(), null),
  /** 钠超过 2200mg. */
  HIGH_SODIUM(DietAlertLevel.AMBER, null, null, List.of(), null),
  /** 没有任何问题. */
  ALL_GOOD(DietAlertLevel.GREEN, null, null, List.of(), null);

  /** 提醒级别. */
  private final DietAlertLevel level;

  /** 一键修正按钮文案；没有一键修正时为 null. */
  private final String fixLabel;

  /** 补充食材的餐次；不补充食材时为 null. */
  private final MealSlot fixSlot;

  /** 补充的食材；不补充食材时为空. */
  private final List<FoodPortion> fixItems;

  /** 一键修正方式；没有一键修正时为 null. */
  private final DietFixAction fixAction;

  /**
   * 校验这条提醒可以一键追加食材.
   *
   * @throws BusinessException 没有可追加的食材时，错误码为 FIX_NOT_APPLICABLE.
   */
  public void checkAddFoods() {
    if (fixAction != DietFixAction.ADD_FOODS) {
      throw new BusinessException(NutritionErrorCode.FIX_NOT_APPLICABLE);
    }
  }
}
