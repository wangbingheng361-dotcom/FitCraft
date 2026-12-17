package com.fitcraft.domain.nutrition;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 饮食记录仓储.
 *
 * @author wbh.
 * @since 2026/12/17 02:12:00.
 */
public interface DietDayRepository {

  /**
   * 查询某天的饮食记录.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @return 饮食记录；当天没有调整过时为空.
   */
  Optional<DietDay> findByUserIdAndDate(Long userId, LocalDate date);

  /**
   * 查询一段日期内的饮食记录.
   *
   * @param userId 用户 id.
   * @param from 起始日期（含）.
   * @param to 结束日期（含）.
   * @return 饮食记录，按日期排列；没有时为空列表.
   */
  List<DietDay> findByUserIdBetween(Long userId, LocalDate from, LocalDate to);

  /**
   * 保存饮食记录：新建或整体覆盖.
   *
   * @param dietDay 饮食记录.
   * @return 持久化后的饮食记录（带 id）.
   */
  DietDay save(DietDay dietDay);

  /**
   * 删除某天的饮食记录，之后该天沿用方案推荐的餐单.
   *
   * @param userId 用户 id.
   * @param date 日期.
   */
  void deleteByUserIdAndDate(Long userId, LocalDate date);
}
