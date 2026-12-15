package com.fitcraft.infrastructure.persistence.identity;

import static com.fitcraft.infrastructure.persistence.identity.table.UserAccountRowTableDef.USER_ACCOUNT_ROW;

import com.fitcraft.domain.identity.UserAccount;
import com.fitcraft.domain.identity.UserAccountRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 用户账号仓储的 MyBatis-Flex 实现.
 *
 * @author wbh.
 * @since 2026/12/15 05:58:03.
 */
@Repository
@RequiredArgsConstructor
public class UserAccountRepositoryImpl implements UserAccountRepository {

  /** user_account Mapper. */
  private final UserAccountMapper userAccountMapper;

  /** 领域模型与 Row 的转换. */
  private final UserAccountRowConverter converter;

  /**
   * 按 openid 查找账号.
   *
   * @param openId 小程序 openid.
   * @return 找到的账号；不存在时为空.
   */
  @Override
  public Optional<UserAccount> findByOpenId(String openId) {
    QueryWrapper query = QueryWrapper.create().where(USER_ACCOUNT_ROW.OPEN_ID.eq(openId));
    return Optional.ofNullable(userAccountMapper.selectOneByQuery(query)).map(converter::toDomain);
  }

  /**
   * 保存账号：无主键时新增，有主键时全列更新（null 也写入，保证清空语义）.
   *
   * @param account 待保存的账号.
   * @return 持久化后的账号.
   */
  @Override
  public UserAccount save(UserAccount account) {
    UserAccountRow row = converter.toRow(account);
    if (row.getId() == null) {
      userAccountMapper.insertSelective(row);
    } else {
      userAccountMapper.update(row, false);
    }
    return converter.toDomain(row);
  }
}
