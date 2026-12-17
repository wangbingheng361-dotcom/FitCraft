package com.fitcraft.domain.nutrition;

import java.util.Objects;

/**
 * 一条饮食把关提醒.
 *
 * @param code 提醒种类，决定级别与一键修正.
 * @param title 标题，如“蛋白缺口 69g”.
 * @param detail 说明.
 * @param excessKcal 超出预算的热量，单位 kcal；只有 {@link DietAlertCode#OVER_BUDGET} 有值，用于大餐对冲.
 * @author wbh.
 * @since 2026/12/17 02:16:00.
 */
public record DietAlert(DietAlertCode code, String title, String detail, Integer excessKcal) {

  /** 校验种类、标题、说明必填. */
  public DietAlert {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(title, "title");
    Objects.requireNonNull(detail, "detail");
  }

  /**
   * 创建不带超出热量的提醒.
   *
   * @param code 提醒种类.
   * @param title 标题.
   * @param detail 说明.
   * @return 提醒.
   */
  public static DietAlert of(DietAlertCode code, String title, String detail) {
    return new DietAlert(code, title, detail, null);
  }

  /**
   * 返回提醒级别.
   *
   * @return 级别.
   */
  public DietAlertLevel level() {
    return code.getLevel();
  }
}
