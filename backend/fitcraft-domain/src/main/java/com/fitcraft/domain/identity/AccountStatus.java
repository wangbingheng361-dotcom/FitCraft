package com.fitcraft.domain.identity;

/**
 * 用户账号状态.
 *
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
public enum AccountStatus {
  /** 正常可用. */
  ACTIVE,
  /** 已停用，禁止登录. */
  DISABLED
}
