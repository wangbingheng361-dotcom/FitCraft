package com.fitcraft.domain.plan;

import java.util.Optional;

/**
 * 用户方案仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/16 22:04:15.
 */
public interface UserPlanRepository {

  /**
   * 查找用户的方案（含已结束的）.
   *
   * @param userId 用户 id.
   * @return 用户方案；从未启用过方案时为空.
   */
  Optional<UserPlan> findByUserId(Long userId);

  /**
   * 保存用户方案：无主键时新增，有主键时整体覆盖.
   *
   * @param plan 用户方案.
   * @return 持久化后的用户方案.
   */
  UserPlan save(UserPlan plan);
}
