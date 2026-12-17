package com.fitcraft.domain.plan;

import java.util.Objects;

/**
 * 用户选定要执行的方案：来自内置方案，或用户自定义的参数.
 *
 * @param templateCode 内置方案编码；自定义方案为 null.
 * @param name 方案名称.
 * @param durationWeeks 周期周数.
 * @param settings 练与吃参数.
 * @author wbh.
 * @since 2026/12/16 21:59:40.
 */
public record PlanSelection(
    String templateCode, String name, int durationWeeks, PlanSettings settings) {

  /** 自定义方案的名称. */
  static final String CUSTOM_PLAN_NAME = "我的自定义方案";

  /** 自定义方案的周期周数，与原型一致固定为 4 周. */
  static final int CUSTOM_DURATION_WEEKS = 4;

  /** 校验名称与参数必填. */
  public PlanSelection {
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(settings, "settings");
  }

  /**
   * 选定内置方案.
   *
   * @param template 内置方案.
   * @return 方案选择.
   */
  public static PlanSelection of(PlanTemplate template) {
    return new PlanSelection(
        template.getCode(),
        template.getName(),
        template.getDurationWeeks(),
        template.getSettings());
  }

  /**
   * 选定自定义方案.
   *
   * @param settings 用户设定的练与吃参数.
   * @return 方案选择.
   */
  public static PlanSelection custom(PlanSettings settings) {
    return new PlanSelection(null, CUSTOM_PLAN_NAME, CUSTOM_DURATION_WEEKS, settings);
  }
}
