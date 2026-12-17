package com.fitcraft.domain.nutrition;

/**
 * 等值换菜分组：同组食材可按等蛋白或等热量互换.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
public enum SwapGroup {
  /** 熟主食（米饭、薯类、面）. */
  STAPLE(FoodCategory.CARB),
  /** 干主食（燕麦、吐司、贝果）. */
  STAPLE_DRY(FoodCategory.CARB),
  /** 低脂蛋白. */
  LEAN_PROTEIN(FoodCategory.PROTEIN),
  /** 含优质脂的蛋白（三文鱼）. */
  FATTY_PROTEIN(FoodCategory.PROTEIN),
  /** 蛋奶. */
  EGG_DAIRY(FoodCategory.PROTEIN),
  /** 绿叶菜与菌菇. */
  GREEN_VEG(FoodCategory.VEGGIE),
  /** 水果与即食蔬果. */
  FRUIT_VEG(FoodCategory.VEGGIE),
  /** 健康油脂与坚果. */
  HEALTHY_FAT(FoodCategory.FAT),
  /** 外食套餐. */
  MEAL_BOX(FoodCategory.DINING),
  /** 饮品. */
  DRINK(FoodCategory.DINING),
  /** 放纵食物，不作为换菜候选. */
  INDULGE(FoodCategory.DINING);

  /** 所属的食材大类. */
  private final FoodCategory category;

  /**
   * 指定所属大类.
   *
   * @param category 食材大类.
   */
  SwapGroup(FoodCategory category) {
    this.category = category;
  }

  /**
   * 取所属的食材大类：分组决定大类，用户自定义食材只选分组.
   *
   * @return 食材大类.
   */
  public FoodCategory category() {
    return category;
  }
}
