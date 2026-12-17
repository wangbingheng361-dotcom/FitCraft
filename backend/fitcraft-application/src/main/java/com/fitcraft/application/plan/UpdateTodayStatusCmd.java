package com.fitcraft.application.plan;

import com.fitcraft.domain.plan.Readiness;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 更新今日状态与训练打卡的入参，整体覆盖当天的记录.
 *
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTodayStatusCmd {

  /** 当日身体状态. */
  @NotNull(message = "今日状态不能为空")
  private Readiness readiness;

  /** 当日训练是否已完成. */
  @NotNull(message = "训练打卡不能为空")
  private Boolean workoutDone;
}
