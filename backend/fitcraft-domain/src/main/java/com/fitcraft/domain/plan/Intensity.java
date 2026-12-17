package com.fitcraft.domain.plan;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 内置方案的训练强度，仅用于展示和选择.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
@Getter
@AllArgsConstructor
public enum Intensity {
  /** 低强度. */
  LOW("低"),
  /** 中等强度. */
  MEDIUM("中"),
  /** 高强度. */
  HIGH("高");

  /** 页面展示名称. */
  private final String label;
}
