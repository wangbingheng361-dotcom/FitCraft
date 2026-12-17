package com.fitcraft.domain.nutrition;

/**
 * 饮食把关提醒的级别.
 *
 * @author wbh.
 * @since 2026/12/17 02:16:00.
 */
public enum DietAlertLevel {
  /** 红色：需要尽快调整（低于代谢底线、明显超预算等）. */
  RED,
  /** 黄色：建议优化. */
  AMBER,
  /** 绿色：把关通过. */
  GREEN,
  /** 提示：当天还没有添加食材. */
  INFO
}
