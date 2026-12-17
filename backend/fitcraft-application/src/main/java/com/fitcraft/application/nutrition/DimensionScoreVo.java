package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.DietDimension;

/**
 * 一个评分维度的得分.
 *
 * @param dimension 维度.
 * @param label 维度中文名称.
 * @param score 得分.
 * @param maxScore 满分.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record DimensionScoreVo(DietDimension dimension, String label, int score, int maxScore) {}
