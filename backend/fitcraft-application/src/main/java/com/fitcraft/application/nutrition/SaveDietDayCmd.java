package com.fitcraft.application.nutrition;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 整体保存某一天餐单的入参：加菜、删菜、调整克重、换菜都在前端改好后整体提交.
 *
 * @author wbh.
 * @since 2026/12/17 03:45:00.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveDietDayCmd {

  /** 各餐；缺少的餐次视为空. */
  @NotNull(message = "餐单不能为空")
  private List<@Valid @NotNull DietMealCmd> meals;
}
