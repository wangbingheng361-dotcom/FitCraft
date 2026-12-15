package com.fitcraft.domain.body;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 身体测量值的统一精度：保留 1 位小数，与表字段 DECIMAL(4,1)/DECIMAL(3,1) 一致.
 *
 * <p>在值对象构造时就按落库精度取整，保证接口返回值与之后从库里读回的值完全相同.
 *
 * @author wbh.
 * @since 2026/12/15 05:29:01.
 */
final class MeasurementPrecision {

  /** 保留的小数位数. */
  private static final int SCALE = 1;

  /** 工具类不允许实例化. */
  private MeasurementPrecision() {}

  /**
   * 按统一精度四舍五入.
   *
   * @param value 测量值，可为 null.
   * @return 保留 1 位小数的测量值；入参为 null 时返回 null.
   */
  static BigDecimal normalize(BigDecimal value) {
    return value == null ? null : value.setScale(SCALE, RoundingMode.HALF_UP);
  }
}
