package com.fitcraft.domain.nutrition;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 饮食评分等级，分数线与原型 {@code engine.js#evaluateDiet} 一致.
 *
 * @author wbh.
 * @since 2026/12/17 02:16:00.
 */
@Getter
@AllArgsConstructor
public enum DietGrade {
  /** 90 分及以上. */
  S("S", "极佳", 90),
  /** 80~89 分. */
  A("A", "达标", 80),
  /** 68~79 分. */
  B("B", "良好", 68),
  /** 52~67 分. */
  C("C", "偏失衡", 52),
  /** 52 分以下. */
  D("D", "预警", 0),
  /** 当天还没有添加食材，不评分. */
  PENDING("-", "待规划", 0);

  /** 等级符号. */
  private final String symbol;

  /** 页面展示名称. */
  private final String label;

  /** 达到该等级的最低分. */
  private final int minScore;

  /**
   * 按分数取等级.
   *
   * @param score 总分.
   * @return 等级，不会是 {@link #PENDING}.
   */
  public static DietGrade of(int score) {
    for (DietGrade grade : values()) {
      if (grade != PENDING && score >= grade.minScore) {
        return grade;
      }
    }
    return D;
  }
}
