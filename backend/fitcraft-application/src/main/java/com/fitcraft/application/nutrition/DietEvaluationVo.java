package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.DietAlertLevel;
import java.util.List;

/**
 * 一天饮食的评分与把关结果.
 *
 * @param totals 全天营养合计.
 * @param score 总分 0~100；没有添加食材时为 0.
 * @param grade 等级符号：S/A/B/C/D，没有添加食材时为“-”.
 * @param gradeLabel 等级中文名称，如“极佳”“待规划”.
 * @param status 状态灯.
 * @param uniqueFoods 食材种数.
 * @param dimensions 五个维度的得分.
 * @param alerts 把关提醒，至少一条.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record DietEvaluationVo(
    NutritionVo totals,
    int score,
    String grade,
    String gradeLabel,
    DietAlertLevel status,
    int uniqueFoods,
    List<DimensionScoreVo> dimensions,
    List<DietAlertVo> alerts) {}
