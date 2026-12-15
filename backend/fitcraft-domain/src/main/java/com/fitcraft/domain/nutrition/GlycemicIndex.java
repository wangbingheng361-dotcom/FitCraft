package com.fitcraft.domain.nutrition;

/**
 * 升糖指数等级；高 GI 碳水占比过高会触发饮食把关提醒.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
public enum GlycemicIndex {
  /** 低 GI（≤ 55）. */
  LOW,
  /** 中 GI（56–69）. */
  MID,
  /** 高 GI（≥ 70）. */
  HIGH
}
