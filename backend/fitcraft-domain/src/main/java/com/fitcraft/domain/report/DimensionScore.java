package com.fitcraft.domain.report;

import java.util.Objects;

/**
 * 身体报告单个维度的得分.
 *
 * @param dimension 维度.
 * @param score 得分，0~100.
 * @author wbh.
 * @since 2026/12/17 17:38:20.
 */
public record DimensionScore(ReportDimension dimension, int score) {

  /** 校验维度必填. */
  public DimensionScore {
    Objects.requireNonNull(dimension, "dimension");
  }
}
