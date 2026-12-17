package com.fitcraft.domain.report;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 身体报告的五个维度及其在综合评分里的权重（原型 {@code generateBodyReport}），权重合计为 1.
 *
 * @author wbh.
 * @since 2026/12/17 17:38:20.
 */
@Getter
@AllArgsConstructor
public enum ReportDimension {
  /** 本周饮食评分的平均值. */
  DIET("本周饮食", new BigDecimal("0.28")),
  /** 蛋白质吃够的程度，关系到减脂期保肌. */
  PROTEIN("蛋白质量", new BigDecimal("0.20")),
  /** 应练的训练完成了多少. */
  WORKOUT("训练履约", new BigDecimal("0.22")),
  /** 睡眠时长与饮水达标情况. */
  RECOVERY("睡眠饮水", new BigDecimal("0.15")),
  /** 体重变化方向是否符合方案目标. */
  TREND("体态趋势", new BigDecimal("0.15"));

  /** 展示名称. */
  private final String label;

  /** 在综合评分里的权重. */
  private final BigDecimal weight;
}
