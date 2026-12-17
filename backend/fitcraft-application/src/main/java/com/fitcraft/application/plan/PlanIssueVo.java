package com.fitcraft.application.plan;

import com.fitcraft.domain.plan.IssueLevel;
import com.fitcraft.domain.plan.PlanCheckCode;

/**
 * 安全把关单项结果视图.
 *
 * @param code 检查项.
 * @param level 严重程度：RED 拦截、AMBER 提醒、GREEN 通过.
 * @param title 结论.
 * @param detail 原因与建议.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record PlanIssueVo(PlanCheckCode code, IssueLevel level, String title, String detail) {}
