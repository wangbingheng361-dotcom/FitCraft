package com.fitcraft.application.plan;

import java.util.List;

/**
 * 方案库的档案初筛结果.
 *
 * @param recommendation 优先了解该方案的理由，未匹配时为空.
 * @param blockers 不允许启用的原因，全部通过时为空列表.
 * @param cautions 启用前需留意的条件.
 * @author Codex.
 * @since 2026/12/20 01:01:31.
 */
public record TemplateAssessmentVo(
    String recommendation, List<String> blockers, List<String> cautions) {}
