package com.fitcraft.domain.plan;

import java.time.LocalDate;
import java.util.Optional;

/**
 * 每日打卡仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/16 22:04:15.
 */
public interface DailyCheckInRepository {

  /**
   * 查找用户某一天的打卡.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @return 打卡；当天尚未打卡时为空.
   */
  Optional<DailyCheckIn> findByUserIdAndDate(Long userId, LocalDate date);

  /**
   * 保存打卡：无主键时新增，有主键时整体覆盖.
   *
   * @param checkIn 打卡.
   * @return 持久化后的打卡.
   */
  DailyCheckIn save(DailyCheckIn checkIn);
}
