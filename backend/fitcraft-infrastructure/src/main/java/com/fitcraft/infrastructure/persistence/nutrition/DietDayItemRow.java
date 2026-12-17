package com.fitcraft.infrastructure.persistence.nutrition;

import com.fitcraft.domain.nutrition.MealSlot;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * diet_day_item 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/17 03:20:00.
 */
@Getter
@Setter
@Table("diet_day_item")
public class DietDayItemRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 所属每日餐单 id. */
  private Long dietDayId;

  /** 餐次. */
  private MealSlot mealSlot;

  /** 食材编码. */
  private String foodCode;

  /** 克重，单位 g. */
  private Integer grams;

  /** 餐内顺序. */
  private Integer sortOrder;
}
