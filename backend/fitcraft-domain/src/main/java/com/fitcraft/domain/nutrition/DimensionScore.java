package com.fitcraft.domain.nutrition;

import java.util.Objects;

/**
 * 一个评分维度的得分.
 *
 * @param dimension 维度.
 * @param score 得分，0 到该维度满分.
 * @author wbh.
 * @since 2026/12/17 02:16:00.
 */
public record DimensionScore(DietDimension dimension, int score) {

  /** 校验维度必填. */
  public DimensionScore {
    Objects.requireNonNull(dimension, "dimension");
  }
}
