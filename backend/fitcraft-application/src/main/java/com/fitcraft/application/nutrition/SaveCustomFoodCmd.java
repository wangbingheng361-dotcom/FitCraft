package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.EnergyUnit;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.SwapGroup;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 新建或修改自定义食材的入参：按包装营养成分表填每 100g 的数值；取值范围由领域层 {@code CustomFoodSpec} 校验.
 *
 * @author wbh.
 * @since 2026/12/17 17:08:40.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveCustomFoodCmd {

  /** 食材名称. */
  @NotBlank(message = "请填写食材名称")
  private String name;

  /** 等值换菜分组，决定食材大类. */
  @NotNull(message = "请选择食材分组")
  private SwapGroup swapGroup;

  /** 每 100g 的能量，单位见 energyUnit. */
  @NotNull(message = "请填写热量")
  @Digits(integer = 5, fraction = 1, message = "热量最多 5 位整数、1 位小数")
  private BigDecimal energy;

  /** 能量单位：千卡或千焦. */
  @NotNull(message = "请选择热量单位")
  private EnergyUnit energyUnit;

  /** 每 100g 蛋白质，单位 g. */
  @NotNull(message = "请填写蛋白质")
  @Digits(integer = 3, fraction = 2, message = "蛋白质最多 3 位整数、2 位小数")
  private BigDecimal proteinG;

  /** 每 100g 碳水化合物，单位 g. */
  @NotNull(message = "请填写碳水")
  @Digits(integer = 3, fraction = 2, message = "碳水最多 3 位整数、2 位小数")
  private BigDecimal carbsG;

  /** 每 100g 脂肪，单位 g. */
  @NotNull(message = "请填写脂肪")
  @Digits(integer = 3, fraction = 2, message = "脂肪最多 3 位整数、2 位小数")
  private BigDecimal fatG;

  /** 每 100g 膳食纤维，单位 g；包装上没有时不填，按 0 计. */
  @Digits(integer = 3, fraction = 2, message = "膳食纤维最多 3 位整数、2 位小数")
  private BigDecimal fiberG;

  /** 每 100g 钠，单位 mg. */
  @NotNull(message = "请填写钠")
  private Integer sodiumMg;

  /** 升糖速度；不确定时前端默认选中等. */
  @NotNull(message = "请选择升糖速度")
  private GlycemicIndex glycemicIndex;

  /** 推荐单份克重，单位 g. */
  @NotNull(message = "请填写推荐单份克重")
  private Integer defaultGrams;

  /** 份量单位，如 根、包、个；不填时为“份”. */
  private String portionUnit;

  /** 每个份量单位的克重，单位 g；不填时为推荐单份克重. */
  @Digits(integer = 4, fraction = 2, message = "每份量单位克重最多 4 位整数、2 位小数")
  private BigDecimal portionUnitGrams;
}
