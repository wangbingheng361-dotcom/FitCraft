package com.fitcraft.application.plan;

import com.fitcraft.domain.plan.Intensity;
import java.util.List;

/**
 * 内置方案视图，方案库卡片与详情共用.
 *
 * @param code 方案编码.
 * @param name 方案名称.
 * @param tag 卡片角标.
 * @param suitableFor 适合人群.
 * @param summary 方案简介.
 * @param equipment 所需器材和场地.
 * @param nutritionTip 日常饮食建议.
 * @param assessment 档案初筛意见，未建档时为空.
 * @param preview 标准状态下周一到周日的预算，未建档或被拦截时为空列表.
 * @param intensity 训练强度.
 * @param intensityLabel 训练强度中文名称.
 * @param durationWeeks 周期周数.
 * @param settings 练与吃参数.
 * @param phases 分周阶段.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record PlanTemplateVo(
    String code,
    String name,
    String tag,
    String suitableFor,
    String summary,
    String equipment,
    String nutritionTip,
    TemplateAssessmentVo assessment,
    List<TemplateDayVo> preview,
    Intensity intensity,
    String intensityLabel,
    int durationWeeks,
    PlanSettingsVo settings,
    List<PlanPhaseVo> phases) {}
