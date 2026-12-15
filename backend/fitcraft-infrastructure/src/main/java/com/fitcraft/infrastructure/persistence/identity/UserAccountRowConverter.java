package com.fitcraft.infrastructure.persistence.identity;

import com.fitcraft.domain.identity.UserAccount;
import org.mapstruct.Mapper;

/**
 * 用户账号 领域模型 ↔ Row 转换.
 *
 * @author wbh.
 * @since 2026/12/15 05:58:03.
 */
@Mapper
public interface UserAccountRowConverter {

  /**
   * 领域模型转 Row.
   *
   * @param account 用户账号.
   * @return 表映射对象.
   */
  UserAccountRow toRow(UserAccount account);

  /**
   * Row 重建领域模型.
   *
   * @param row 表映射对象.
   * @return 用户账号.
   */
  UserAccount toDomain(UserAccountRow row);
}
