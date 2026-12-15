package com.fitcraft.domain.nutrition;

import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 食材聚合根：食材库中的一条标准食材，营养成分按每 100g 记录.
 *
 * <p>食材库由运营维护，用户侧只读；{@code builder()} 供仓储重建与种子数据使用.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class Food {

  /** 食材主键. */
  private final Long id;

  /** 食材业务编码，如 brown_rice；前端据此定位食材图片. */
  private final String code;

  /** 食材名称，如 糙米饭. */
  private final String name;

  /** 食材大类. */
  private final FoodCategory category;

  /** 等值换菜分组. */
  private final SwapGroup swapGroup;

  /** 每 100g 的营养成分. */
  private final NutritionFacts nutritionPer100g;

  /** 升糖指数等级. */
  private final GlycemicIndex glycemicIndex;

  /** 推荐单份克重，单位 g. */
  private final int defaultGrams;

  /** 手掌法份量描述，如 1拳、1掌心，供不称重的用户估算. */
  private final String handPortion;

  /** 展示标签，如 低GI、高蛋白. */
  private final List<String> tags;

  /** 放纵食物预警；普通食材为 null. */
  private final FoodWarning warning;

  /**
   * 计算指定克重的营养成分.
   *
   * @param grams 实际克重.
   * @return 该克重对应的营养成分.
   */
  public NutritionFacts nutritionFor(int grams) {
    return nutritionPer100g.forGrams(grams);
  }

  /**
   * 计算推荐单份的营养成分.
   *
   * @return 按推荐单份克重折算的营养成分.
   */
  public NutritionFacts defaultPortionNutrition() {
    return nutritionFor(defaultGrams);
  }

  /**
   * 判断是否为放纵食物.
   *
   * @return 带预警标记时返回 true.
   */
  public boolean isIndulgence() {
    return warning != null;
  }
}
