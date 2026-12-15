package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.NutritionFacts;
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
  @Mapping(target = "per100g", source = "nutritionPer100g")
  @Mapping(target = "defaultPortion", source = "food", qualifiedByName = "defaultPortion")
  FoodVo toVo(Food food);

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
