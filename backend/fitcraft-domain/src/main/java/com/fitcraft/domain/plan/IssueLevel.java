package com.fitcraft.domain.plan;

/**
 * 把关结果单项的严重程度.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
public enum IssueLevel {
  /** 红色拦截：存在时不允许启用方案. */
  RED,
  /** 黄色提醒：建议优化，可以启用. */
  AMBER,
  /** 绿色：全部检查通过. */
  GREEN
}
