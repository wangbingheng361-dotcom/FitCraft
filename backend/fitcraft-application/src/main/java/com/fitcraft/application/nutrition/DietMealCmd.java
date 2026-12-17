package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.MealSlot;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 保存餐单时的一餐.
 *
 * @author wbh.
 * @since 2026/12/17 03:45:00.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DietMealCmd {

  /** 餐次. */
  @NotNull(message = "餐次不能为空")
  private MealSlot slot;

  /** 本餐食材，按展示顺序排列；为空列表表示清空本餐. */
  @NotNull(message = "食材列表不能为空")
  private List<@Valid @NotNull DietItemCmd> items;
}
