package com.fitcraft.infrastructure.persistence.plan;

import com.fitcraft.domain.plan.Readiness;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * daily_check_in 表映射.
 *
 * @author wbh.
 * @since 2026/12/16 22:58:20.
 */
@Getter
@Setter
@Table("daily_check_in")
public class DailyCheckInRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 用户 id. */
  private Long userId;

  /** 打卡日期，与用户 id 组成唯一键. */
  private LocalDate checkDate;

  /** 身体状态. */
  private Readiness readiness;

  /** 当日训练是否完成. */
  private Boolean workoutDone;

  /** 当日饮水量，单位 ml. */
  private Integer waterMl;

  /** 昨晚睡眠时长（小时），未记录为空. */
  private BigDecimal sleepHours;
}
