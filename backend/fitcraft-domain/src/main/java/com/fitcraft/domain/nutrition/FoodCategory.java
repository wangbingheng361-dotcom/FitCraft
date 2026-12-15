package com.fitcraft.domain.nutrition;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 食材大类，决定食材库分组与备餐清单归类.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
@Getter
@AllArgsConstructor
public enum FoodCategory {
  /** 主食碳水. */
  CARB("主食碳水"),
  /** 优质蛋白. */
  PROTEIN("优质蛋白"),
  /** 蔬果纤维. */
  VEGGIE("蔬果纤维"),
  /** 优质脂肪. */
  FAT("优质脂肪"),
  /** 外食与饮品，不计入备餐采购清单. */
  DINING("外食饮品");

  /** 页面展示名称. */
  private final String label;
}
