package com.fitcraft.domain.nutrition;

/**
 * 等值换菜分组：同组食材可按等蛋白或等热量互换.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
public enum SwapGroup {
  /** 熟主食（米饭、薯类、面）. */
  STAPLE,
  /** 干主食（燕麦、吐司、贝果）. */
  STAPLE_DRY,
  /** 低脂蛋白. */
  LEAN_PROTEIN,
  /** 含优质脂的蛋白（三文鱼）. */
  FATTY_PROTEIN,
  /** 蛋奶. */
  EGG_DAIRY,
  /** 绿叶菜与菌菇. */
  GREEN_VEG,
  /** 水果与即食蔬果. */
  FRUIT_VEG,
  /** 健康油脂与坚果. */
  HEALTHY_FAT,
  /** 外食套餐. */
  MEAL_BOX,
  /** 饮品. */
  DRINK,
  /** 放纵食物，不作为换菜候选. */
  INDULGE
}
