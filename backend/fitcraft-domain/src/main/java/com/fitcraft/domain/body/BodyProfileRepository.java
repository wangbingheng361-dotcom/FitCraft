package com.fitcraft.domain.body;

import java.util.Optional;

/**
 * 身体档案仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
public interface BodyProfileRepository {

  /**
   * 查找用户的身体档案.
   *
   * @param userId 用户 id.
   * @return 档案；用户尚未建档时为空.
   */
  Optional<BodyProfile> findByUserId(Long userId);

  /**
   * 保存档案：无主键时新增，有主键时更新.
   *
   * @param profile 待保存的档案.
   * @return 持久化后的档案（新增时带上数据库生成的主键）.
   */
  BodyProfile save(BodyProfile profile);
}
