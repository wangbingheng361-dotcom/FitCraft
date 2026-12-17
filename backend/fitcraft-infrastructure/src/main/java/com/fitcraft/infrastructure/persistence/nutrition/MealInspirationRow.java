package com.fitcraft.infrastructure.persistence.nutrition;

import com.fitcraft.domain.nutrition.MealSlot;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * meal_inspiration 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/17 03:20:00.
 */
@Getter
@Setter
@Table("meal_inspiration")
public class MealInspirationRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 灵感编码. */
  private String code;

  /** 适用餐次. */
  private MealSlot mealSlot;

  /** 场景. */
  private String scene;

  /** 名称. */
  private String title;

  /** 展示排序. */
  private Integer sortOrder;
}
