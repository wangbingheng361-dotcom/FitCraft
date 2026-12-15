package com.fitcraft.domain.nutrition;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 放纵食物预警类型；带预警的食材会扣洁净分并触发提醒.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
@Getter
@AllArgsConstructor
public enum FoodWarning {
  /** 添加糖高（全糖奶茶等）. */
  ADDED_SUGAR("高糖"),
  /** 高油高钠（炸鸡等）. */
  HIGH_FAT_SODIUM("高油高钠");

  /** 页面展示名称. */
  private final String label;
}
