package com.fitcraft.application.report;

import com.fitcraft.domain.report.ReportDimension;

/**
 * 身体报告单个维度的得分视图.
 *
 * @param dimension 维度.
 * @param label 维度名称.
 * @param score 得分，0~100.
 * @author wbh.
 * @since 2026/12/17 17:44:38.
 */
public record ReportScoreVo(ReportDimension dimension, String label, int score) {}
