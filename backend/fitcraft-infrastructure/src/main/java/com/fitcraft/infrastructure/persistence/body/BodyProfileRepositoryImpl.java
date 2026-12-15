package com.fitcraft.infrastructure.persistence.body;

import static com.fitcraft.infrastructure.persistence.body.table.BodyProfileRowTableDef.BODY_PROFILE_ROW;

import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.BodyProfileRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 身体档案仓储的 MyBatis-Flex 实现.
 *
 * @author wbh.
 * @since 2026/12/15 06:04:44.
 */
@Repository
@RequiredArgsConstructor
public class BodyProfileRepositoryImpl implements BodyProfileRepository {

  /** body_profile Mapper. */
  private final BodyProfileMapper bodyProfileMapper;

  /** 领域模型与 Row 的转换. */
  private final BodyProfileRowConverter converter;

  /**
   * 查找用户的身体档案.
   *
   * @param userId 用户 id.
   * @return 档案；用户尚未建档时为空.
   */
  @Override
  public Optional<BodyProfile> findByUserId(Long userId) {
    QueryWrapper query = QueryWrapper.create().where(BODY_PROFILE_ROW.USER_ID.eq(userId));
    return Optional.ofNullable(bodyProfileMapper.selectOneByQuery(query)).map(converter::toDomain);
  }

  /**
   * 保存档案：无主键时新增，有主键时全列更新（体脂、围度被清空时同步写入 null）.
   *
   * @param profile 待保存的档案.
   * @return 持久化后的档案.
   */
  @Override
  public BodyProfile save(BodyProfile profile) {
    BodyProfileRow row = converter.toRow(profile);
    if (row.getId() == null) {
      bodyProfileMapper.insertSelective(row);
    } else {
      bodyProfileMapper.update(row, false);
    }
    return converter.toDomain(row);
  }
}
