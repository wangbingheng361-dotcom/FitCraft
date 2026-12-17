package com.fitcraft.application.plan;

/**
 * 方案分周阶段视图.
 *
 * @param week 第几周.
 * @param title 阶段主题.
 * @param description 本周重点说明.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record PlanPhaseVo(int week, String title, String description) {}
