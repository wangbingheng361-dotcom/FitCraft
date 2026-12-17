package com.fitcraft.infrastructure.persistence.plan;

import com.fitcraft.domain.nutrition.MealSlot;
import com.fitcraft.domain.plan.MealTemplateKind;
import com.fitcraft.domain.plan.MealTemplateVariant;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * meal_template_item 表映射.
 *
 * @author wbh.
 * @since 2026/12/16 22:58:20.
 */
@Getter
@Setter
@Table("meal_template_item")
public class MealTemplateItemRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 所属模板. */
  private MealTemplateKind template;

  /** 模板版本. */
  private MealTemplateVariant variant;

  /** 餐次. */
  private MealSlot mealSlot;

  /** 食材编码. */
  private String foodCode;

  /** 模板克重，单位 g. */
  private Integer grams;

  /** 模板内排序. */
  private Integer sortOrder;
}
