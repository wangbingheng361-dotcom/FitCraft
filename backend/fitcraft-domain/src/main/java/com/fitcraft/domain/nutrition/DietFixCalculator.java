package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.BusinessException;
import java.util.ArrayList;
import java.util.List;

/**
 * 一键补足的份量计算：低于安全热量下限时按缺口折算，其余提醒追加固定份量.
 *
 * <p>原型的“补足加餐”固定追加约 362 kcal（全麦吐司 70g、希腊酸奶 150g、坚果 15g），只差几 kcal 时一键补足会冲过“目标 + 250
 * kcal”，变成红色“超出该日预算”. 这里改为按缺口依次追加，最后一种按 10g 取到刚好补足；缺口超过整份时与原型一致，补完整份.
 *
 * <p>无状态纯计算，由启动模块注册为单例 Bean.
 *
 * @author wbh.
 * @since 2026/12/17 16:14:38.
 */
public final class DietFixCalculator {

  /** 折算份量时克重的步长，单位 g；与单份食材的最小克重一致. */
  private static final int GRAM_STEP = MealItem.MIN_GRAMS;

  /**
   * 计算一键补足要追加的食材.
   *
   * @param code 提醒.
   * @param fixedPortions 提醒对应的固定份量，顺序与 {@link DietAlertCode#getFixItems()} 一致.
   * @param meals 当天当前的四餐.
   * @param targets 当天目标.
   * @return 要追加到 {@link DietAlertCode#getFixSlot()} 的食材.
   * @throws BusinessException 提醒没有可追加的食材，或当天热量已不低于安全下限时，错误码为 FIX_NOT_APPLICABLE.
   */
  public List<MealItem> fixItems(
      DietAlertCode code, List<MealItem> fixedPortions, List<Meal> meals, DietTargets targets) {
    code.checkAddFoods();
    if (code != DietAlertCode.BELOW_BMR) {
      return List.copyOf(fixedPortions);
    }
    int gap = targets.safeMinKcal() - meals.stream().mapToInt(Meal::energyKcal).sum();
    if (gap <= 0) {
      throw new BusinessException(
          NutritionErrorCode.FIX_NOT_APPLICABLE,
          "当天热量已不低于安全下限（" + targets.safeMinKcal() + " kcal），无需补足加餐");
    }
    List<MealItem> items = new ArrayList<>();
    int remaining = gap;
    for (MealItem portion : fixedPortions) {
      if (remaining <= 0) {
        break;
      }
      MealItem added = covering(portion, remaining);
      items.add(added);
      remaining -= added.nutrition().energyKcal();
    }
    return List.copyOf(items);
  }

  /**
   * 取刚好补足剩余缺口的份量：从 10g 起按 10g 递增，不超过整份.
   *
   * @param portion 整份.
   * @param remainingKcal 剩余缺口，单位 kcal.
   * @return 补足缺口的份量；整份也不够时为整份.
   */
  private static MealItem covering(MealItem portion, int remainingKcal) {
    for (int grams = GRAM_STEP; grams < portion.grams(); grams += GRAM_STEP) {
      MealItem candidate = MealItem.of(portion.food(), grams);
      if (candidate.nutrition().energyKcal() >= remainingKcal) {
        return candidate;
      }
    }
    return portion;
  }
}
