package com.fitcraft.domain.shared;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 闭区间形式的数值范围，用于业务取值校验与区间类计算结果（如理想体重区间）.
 *
 * @param min 下限（含）.
 * @param max 上限（含）.
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
public record DecimalRange(BigDecimal min, BigDecimal max) {

  /**
   * 校验上下限非空且不倒挂.
   *
   * @throws IllegalArgumentException 下限大于上限时.
   */
  public DecimalRange {
    Objects.requireNonNull(min, "min");
    Objects.requireNonNull(max, "max");
    if (min.compareTo(max) > 0) {
      throw new IllegalArgumentException("区间下限大于上限: " + min + " > " + max);
    }
  }

  /**
   * 用字符串字面量构造区间，避免 double 精度误差.
   *
   * @param min 下限（含）.
   * @param max 上限（含）.
   * @return 数值区间.
   */
  public static DecimalRange of(String min, String max) {
    return new DecimalRange(new BigDecimal(min), new BigDecimal(max));
  }

  /**
   * 判断取值是否落在区间内.
   *
   * @param value 待判断的取值.
   * @return 落在闭区间内返回 true.
   */
  public boolean contains(BigDecimal value) {
    return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
  }

  /**
   * 校验取值落在区间内，否则抛出带字段名与合理范围的业务异常.
   *
   * @param value 待校验的取值.
   * @param errorCode 越界时使用的错误码.
   * @param fieldLabel 字段的中文名称，拼入提示语.
   * @throws BusinessException 取值越界时.
   */
  public void check(BigDecimal value, ErrorCode errorCode, String fieldLabel) {
    if (!contains(value)) {
      throw new BusinessException(
          errorCode,
          fieldLabel
              + "须在 "
              + min.toPlainString()
              + "~"
              + max.toPlainString()
              + " 之间，当前为 "
              + value.toPlainString());
    }
  }
}
