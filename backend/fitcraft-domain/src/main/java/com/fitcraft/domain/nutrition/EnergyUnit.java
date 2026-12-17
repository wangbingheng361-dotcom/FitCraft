package com.fitcraft.domain.nutrition;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 能量单位：用户按包装营养成分表录入食材时可以填千焦（国内包装常用）或千卡，统一换算成千卡保存.
 *
 * @author wbh.
 * @since 2026/12/17 17:02:22.
 */
public enum EnergyUnit {
  /** 千卡. */
  KCAL,
  /** 千焦，1 kcal = 4.184 kJ. */
  KJ;

  /** 每千卡对应的千焦数. */
  private static final BigDecimal KJ_PER_KCAL = new BigDecimal("4.184");

  /**
   * 换算成千卡，四舍五入到整数.
   *
   * @param energy 以本单位表示的能量.
   * @return 千卡数.
   */
  public int toKcal(BigDecimal energy) {
    BigDecimal kcal =
        switch (this) {
          case KCAL -> energy;
          case KJ -> energy.divide(KJ_PER_KCAL, 0, RoundingMode.HALF_UP);
        };
    return kcal.setScale(0, RoundingMode.HALF_UP).intValueExact();
  }
}
