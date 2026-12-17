package com.fitcraft.application.plan;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 记录今日饮水量的入参，整体覆盖当天的饮水量（前端每杯累加 250ml 后提交）.
 *
 * @author wbh.
 * @since 2026/12/17 03:35:00.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateWaterCmd {

  /** 当日饮水量，单位 ml. */
  @NotNull(message = "饮水量不能为空")
  private Integer waterMl;
}
