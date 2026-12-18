package com.fitcraft.infrastructure.persistence.nutrition;

import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.Macronutrients;
import com.fitcraft.domain.nutrition.NutritionFacts;
import com.fitcraft.domain.nutrition.PortionUnit;
import com.fitcraft.infrastructure.persistence.shared.DelimitedColumns;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 食材 Row → 领域模型转换：拍平的营养列组装为值对象，标签列拆分为列表.
 *
 * @author wbh.
 * @since 2026/12/15 06:09:12.
 */
@Mapper
public interface FoodRowConverter {

  /**
   * Row 重建领域模型.
   *
   * @param row 表映射对象.
   * @return 食材.
   */
  @Mapping(target = "nutritionPer100g", source = ".")
  @Mapping(target = "portionUnit", source = ".")
  Food toDomain(FoodRow row);

  /**
   * 批量重建领域模型.
   *
   * @param rows 表映射对象列表.
   * @return 食材列表.
   */
  List<Food> toDomains(List<FoodRow> rows);

  /**
   * 领域模型转 Row；排序与启用状态由仓储按场景填写.
   *
   * @param food 食材.
   * @return 表映射对象.
   */
  @Mapping(target = "energyKcal", source = "nutritionPer100g.energyKcal")
  @Mapping(target = "proteinG", source = "nutritionPer100g.macros.proteinG")
  @Mapping(target = "carbsG", source = "nutritionPer100g.macros.carbsG")
  @Mapping(target = "fatG", source = "nutritionPer100g.macros.fatG")
  @Mapping(target = "fiberG", source = "nutritionPer100g.fiberG")
  @Mapping(target = "sodiumMg", source = "nutritionPer100g.sodiumMg")
  @Mapping(target = "portionUnit", source = "portionUnit.name")
  @Mapping(target = "portionUnitGrams", source = "portionUnit.grams")
  @Mapping(target = "sortOrder", ignore = true)
  @Mapping(target = "enabled", ignore = true)
  FoodRow toRow(Food food);

  /**
   * 营养列组装为营养成分值对象.
   *
   * <p>显式构造而不交给 MapStruct：值对象上的 {@code forGrams}/{@code scale} 会被误判为 fluent setter.
   *
   * @param row 表映射对象.
   * @return 每 100g 营养成分.
   */
  default NutritionFacts toNutrition(FoodRow row) {
    Macronutrients macros = new Macronutrients(row.getProteinG(), row.getCarbsG(), row.getFatG());
    return new NutritionFacts(row.getEnergyKcal(), macros, row.getFiberG(), row.getSodiumMg());
  }

  /**
   * 份量单位列组装为值对象.
   *
   * @param row 表映射对象.
   * @return 份量单位.
   */
  default PortionUnit toPortionUnit(FoodRow row) {
    return new PortionUnit(row.getPortionUnit(), row.getPortionUnitGrams());
  }

  /**
   * 标签列解码为列表.
   *
   * @param column 逗号分隔的标签.
   * @return 标签列表.
   */
  default List<String> toTags(String column) {
    return DelimitedColumns.splitToList(column);
  }

  /**
   * 标签列表编码为逗号分隔的列.
   *
   * @param tags 标签列表.
   * @return 逗号分隔的标签.
   */
  default String toTagsColumn(List<String> tags) {
    return DelimitedColumns.joinInOrder(tags);
  }
}
