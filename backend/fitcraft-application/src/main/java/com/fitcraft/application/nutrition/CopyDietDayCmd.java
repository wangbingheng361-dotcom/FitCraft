package com.fitcraft.application.nutrition;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 把某一天的餐单复制到本周另一天的入参.
 *
 * @author wbh.
 * @since 2026/12/17 03:45:00.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CopyDietDayCmd {

  /** 目标日期，须在本周内. */
  @NotNull(message = "目标日期不能为空")
  private LocalDate targetDate;
}
