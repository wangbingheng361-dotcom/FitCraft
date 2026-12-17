package com.fitcraft.domain.plan;

import java.util.Objects;

/**
 * 安全把关的一条结果.
 *
 * @param code 检查项.
 * @param level 严重程度.
 * @param title 结论，如 每周 7 天无休息日.
 * @param detail 原因与建议.
 * @author wbh.
 * @since 2026/12/16 22:08:30.
 */
public record PlanIssue(PlanCheckCode code, IssueLevel level, String title, String detail) {

  /** 校验各项必填. */
  public PlanIssue {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(level, "level");
    Objects.requireNonNull(title, "title");
    Objects.requireNonNull(detail, "detail");
  }
}
