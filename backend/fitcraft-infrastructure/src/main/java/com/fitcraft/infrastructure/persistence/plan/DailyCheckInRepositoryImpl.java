package com.fitcraft.infrastructure.persistence.plan;

import static com.fitcraft.infrastructure.persistence.plan.table.DailyCheckInRowTableDef.DAILY_CHECK_IN_ROW;

import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.DailyCheckInRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 每日打卡仓储的 MyBatis-Flex 实现.
 *
 * @author wbh.
 * @since 2026/12/16 23:02:40.
 */
@Repository
@RequiredArgsConstructor
public class DailyCheckInRepositoryImpl implements DailyCheckInRepository {

  /** daily_check_in Mapper. */
  private final DailyCheckInMapper checkInMapper;

  /** 领域模型与 Row 的转换. */
  private final PlanRowConverter converter;

  /**
   * 查找用户某一天的打卡.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @return 打卡；当天尚未打卡时为空.
   */
  @Override
  public Optional<DailyCheckIn> findByUserIdAndDate(Long userId, LocalDate date) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(DAILY_CHECK_IN_ROW.USER_ID.eq(userId))
            .and(DAILY_CHECK_IN_ROW.CHECK_DATE.eq(date));
    return Optional.ofNullable(checkInMapper.selectOneByQuery(query)).map(converter::toCheckIn);
  }

  /**
   * 查询一段日期内的打卡.
   *
   * @param userId 用户 id.
   * @param from 起始日期（含）.
   * @param to 结束日期（含）.
   * @return 打卡，按日期排列.
   */
  @Override
  public List<DailyCheckIn> findByUserIdBetween(Long userId, LocalDate from, LocalDate to) {
    QueryWrapper query =
        QueryWrapper.create()
            .where(DAILY_CHECK_IN_ROW.USER_ID.eq(userId))
            .and(DAILY_CHECK_IN_ROW.CHECK_DATE.between(from, to))
            .orderBy(DAILY_CHECK_IN_ROW.CHECK_DATE.asc());
    return checkInMapper.selectListByQuery(query).stream().map(converter::toCheckIn).toList();
  }

  /**
   * 保存打卡：无主键时新增，有主键时全列更新.
   *
   * @param checkIn 打卡.
   * @return 持久化后的打卡.
   */
  @Override
  public DailyCheckIn save(DailyCheckIn checkIn) {
    DailyCheckInRow row = converter.toRow(checkIn);
    if (row.getId() == null) {
      checkInMapper.insertSelective(row);
    } else {
      checkInMapper.update(row, false);
    }
    return converter.toCheckIn(row);
  }
}
