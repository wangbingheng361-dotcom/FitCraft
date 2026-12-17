package com.fitcraft.application.nutrition;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 保存餐单时的一份食材；克重范围由领域层校验.
 *
 * @author wbh.
 * @since 2026/12/17 03:45:00.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DietItemCmd {

  /** 食材编码. */
  @NotBlank(message = "食材编码不能为空")
  private String foodCode;

  /** 克重，单位 g. */
  @NotNull(message = "克重不能为空")
  private Integer grams;
}
