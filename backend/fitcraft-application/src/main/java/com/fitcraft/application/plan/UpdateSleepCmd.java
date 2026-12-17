package com.fitcraft.application.plan;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 记录昨晚睡眠时长的入参，整体覆盖当天记录的睡眠.
 *
 * @author wbh.
 * @since 2026/12/17 17:42:06.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSleepCmd {

  /** 昨晚睡眠时长，单位小时；范围由领域层校验. */
  @NotNull(message = "睡眠时长不能为空")
  private BigDecimal sleepHours;
}
