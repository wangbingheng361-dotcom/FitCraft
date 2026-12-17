package com.fitcraft.infrastructure.persistence.body;

import static com.fitcraft.infrastructure.persistence.body.table.WeightRecordRowTableDef.WEIGHT_RECORD_ROW;

import com.fitcraft.domain.body.WeightRecord;
import com.fitcraft.domain.body.WeightRecordRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 体重记录仓储的 MyBatis-Flex 实现.
 *
 * @author wbh.
 * @since 2026/12/17 17:40:42.
 */
@Repository
@RequiredArgsConstructor
public class WeightRecordRepositoryImpl implements WeightRecordRepository {

  /** 体重记录 Mapper. */
  private final WeightRecordMapper weightRecordMapper;

  /** Row 与领域模型的转换器. */
  private final WeightRecordRowConverter converter;

  /**
   * 按用户与日期查找体重记录.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @return 记录；当天没有记录时为空.
   */
  @Override
  public Optional<WeightRecord> findByUserIdAndDate(Long userId, LocalDate date) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(WEIGHT_RECORD_ROW.USER_ID.eq(userId))
            .and(WEIGHT_RECORD_ROW.RECORD_DATE.eq(date));
    return Optional.ofNullable(weightRecordMapper.selectOneByQuery(query)).map(converter::toDomain);
  }

  /**
   * 查找某天及之前日期最大的一条记录.
   *
   * @param userId 用户 id.
   * @param date 截止日期（含）.
   * @return 记录；没有时为空.
   */
  @Override
  public Optional<WeightRecord> findLatestOnOrBefore(Long userId, LocalDate date) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(WEIGHT_RECORD_ROW.USER_ID.eq(userId))
            .and(WEIGHT_RECORD_ROW.RECORD_DATE.le(date))
            .orderBy(WEIGHT_RECORD_ROW.RECORD_DATE.desc())
            .limit(1);
    return Optional.ofNullable(weightRecordMapper.selectOneByQuery(query)).map(converter::toDomain);
  }

  /**
   * 查询一段日期内的记录.
   *
   * @param userId 用户 id.
   * @param from 起始日期（含）.
   * @param to 结束日期（含）.
   * @return 记录，按日期升序.
   */
  @Override
  public List<WeightRecord> findByUserIdBetween(Long userId, LocalDate from, LocalDate to) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(WEIGHT_RECORD_ROW.USER_ID.eq(userId))
            .and(WEIGHT_RECORD_ROW.RECORD_DATE.between(from, to))
            .orderBy(WEIGHT_RECORD_ROW.RECORD_DATE.asc());
    return weightRecordMapper.selectListByQuery(query).stream().map(converter::toDomain).toList();
  }

  /**
   * 保存记录：无主键时新增（库默认值生效），有主键时整体覆盖（清空的可选字段会真正清空）.
   *
   * @param record 记录.
   * @return 持久化后的记录.
   */
  @Override
  public WeightRecord save(WeightRecord record) {
    WeightRecordRow row = converter.toRow(record);
    if (row.getId() == null) {
      weightRecordMapper.insertSelective(row);
    } else {
      weightRecordMapper.update(row, false);
    }
    return converter.toDomain(row);
  }
}
