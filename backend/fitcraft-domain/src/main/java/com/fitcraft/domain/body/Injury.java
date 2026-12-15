package com.fitcraft.domain.body;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 伤病与敏感部位，方案把关时据此拦截高冲击动作.
 *
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
@Getter
@AllArgsConstructor
public enum Injury {
  /** 膝盖不适：禁止 HIIT 跳跃类训练，替换为护膝有氧. */
  KNEE("膝盖不适"),
  /** 腰椎敏感：避免大重量脊柱负荷动作. */
  LUMBAR("腰椎敏感");

  /** 页面展示名称. */
  private final String label;
}
