package com.fitcraft.domain.plan;

import java.util.Objects;

/**
 * 方案的一个阶段：每周一个主题，执行页据此展示当前周的重点.
 *
 * @param week 第几周，从 1 开始.
 * @param title 阶段主题，如 适应启动.
 * @param description 本周重点说明.
 * @author wbh.
 * @since 2026/12/16 21:59:40.
 */
public record PlanPhase(int week, String title, String description) {

  /** 校验主题与说明必填. */
  public PlanPhase {
    Objects.requireNonNull(title, "title");
    Objects.requireNonNull(description, "description");
  }
}
