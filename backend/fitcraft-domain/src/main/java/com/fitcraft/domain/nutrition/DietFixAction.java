package com.fitcraft.domain.nutrition;

/**
 * 饮食把关提醒的一键修正方式.
 *
 * @author wbh.
 * @since 2026/12/17 03:05:00.
 */
public enum DietFixAction {
  /** 往指定的一餐追加固定的食材. */
  ADD_FOODS,
  /** 打开大餐对冲，按超出的热量给出 48 小时温和对冲建议. */
  OPEN_RESCUE
}
