package com.fitcraft.domain.identity;

import java.util.Optional;

/**
 * 用户账号仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
public interface UserAccountRepository {

  /**
   * 按 openid 查找账号.
   *
   * @param openId 小程序 openid.
   * @return 找到的账号；不存在时为空.
   */
  Optional<UserAccount> findByOpenId(String openId);

  /**
   * 保存账号：无主键时新增，有主键时更新.
   *
   * @param account 待保存的账号.
   * @return 持久化后的账号（新增时带上数据库生成的主键）.
   */
  UserAccount save(UserAccount account);
}
