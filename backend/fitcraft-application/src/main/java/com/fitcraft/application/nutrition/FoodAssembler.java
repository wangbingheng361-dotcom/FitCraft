package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.CustomFoodSpec;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.Macronutrients;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.nutrition.NutritionFacts;
import com.fitcraft.domain.nutrition.PortionUnit;
import java.math.BigDecimal;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * 食材的对象转换：领域模型 → Vo.
 *
 * @author wbh.
 * @since 2026/12/15 05:44:20.
 */
@Mapper
public interface FoodAssembler {

  /**
   * 食材转视图.
   *
   * @param food 食材.
   * @return 食材视图.
   */
  @Mapping(
      target = "handPortion",
      expression = "java(food.describePortion(food.getDefaultGrams()))")
  @Mapping(target = "per100g", source = "nutritionPer100g")
  @Mapping(target = "defaultPortion", source = "food", qualifiedByName = "defaultPortion")
  FoodVo toVo(Food food);

  /**
   * 份量预览转视图.
   *
   * @param item 按预览份量计算的餐单食材.
   * @return 份量预览.
   */
  default PortionPreviewVo toPreviewVo(MealItem item) {
    return new PortionPreviewVo(
        item.food().getCode(),
        item.grams(),
        item.food().getPortionUnit().unitsFor(item.grams()),
        item.handPortion(),
        toVo(item.nutrition()));
  }

  /**
   * 份量单位转视图，附带由领域模型算出的份数范围.
   *
   * @param unit 份量单位.
   * @return 份量单位视图.
   */
  default PortionUnitVo toUnitVo(PortionUnit unit) {
    return new PortionUnitVo(unit.name(), unit.grams(), unit.minUnits(), unit.maxUnits());
  }

  /**
   * 推荐单份营养转视图.
   *
   * @param food 食材.
   * @return 推荐单份的营养视图.
   */
  @Named("defaultPortion")
  default NutritionVo defaultPortion(Food food) {
    return toVo(food.defaultPortionNutrition());
  }

  /**
   * 批量转视图.
   *
   * @param foods 食材列表.
   * @return 食材视图列表.
   */
  List<FoodVo> toVos(List<Food> foods);

  /**
   * 入参转为自定义食材内容：能量按单位换算成千卡，未填的膳食纤维按 0 计；取值范围由领域层校验.
   *
   * @param cmd 新建或修改自定义食材的入参.
   * @return 自定义食材内容.
   */
  default CustomFoodSpec toSpec(SaveCustomFoodCmd cmd) {
    Macronutrients macros = new Macronutrients(cmd.getProteinG(), cmd.getCarbsG(), cmd.getFatG());
    BigDecimal fiber = cmd.getFiberG() == null ? BigDecimal.ZERO : cmd.getFiberG();
    NutritionFacts per100g =
        new NutritionFacts(
            cmd.getEnergyUnit().toKcal(cmd.getEnergy()), macros, fiber, cmd.getSodiumMg());
    return new CustomFoodSpec(
        cmd.getName(),
        cmd.getSwapGroup(),
        per100g,
        cmd.getGlycemicIndex(),
        cmd.getDefaultGrams(),
        cmd.getPortionUnit(),
        cmd.getPortionUnitGrams());
  }

  /**
   * 营养成分转视图，三大营养素拍平.
   *
   * @param facts 营养成分.
   * @return 营养视图.
   */
  @Mapping(target = "proteinG", source = "macros.proteinG")
  @Mapping(target = "carbsG", source = "macros.carbsG")
  @Mapping(target = "fatG", source = "macros.fatG")
  NutritionVo toVo(NutritionFacts facts);
}
