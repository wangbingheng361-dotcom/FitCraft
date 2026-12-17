package com.fitcraft.domain.body;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 体重记录仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/17 17:37:42.
 */
public interface WeightRecordRepository {

  /**
   * 查找用户某一天的体重记录.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @return 记录；当天没有记录时为空.
   */
  Optional<WeightRecord> findByUserIdAndDate(Long userId, LocalDate date);

  /**
   * 查找用户在某天及之前的最后一条记录.
   *
   * @param userId 用户 id.
   * @param date 截止日期（含）.
   * @return 记录；没有时为空.
   */
  Optional<WeightRecord> findLatestOnOrBefore(Long userId, LocalDate date);

  /**
   * 查询一段日期内的记录.
   *
   * @param userId 用户 id.
   * @param from 起始日期（含）.
   * @param to 结束日期（含）.
   * @return 记录，按日期升序；没有时为空列表.
   */
  List<WeightRecord> findByUserIdBetween(Long userId, LocalDate from, LocalDate to);

  /**
   * 保存记录：无主键时新增，有主键时整体覆盖.
   *
   * @param record 记录.
   * @return 持久化后的记录.
   */
  WeightRecord save(WeightRecord record);
}
