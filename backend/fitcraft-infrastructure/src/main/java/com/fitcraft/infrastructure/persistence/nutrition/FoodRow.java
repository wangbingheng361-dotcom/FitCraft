package com.fitcraft.infrastructure.persistence.nutrition;

import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodWarning;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.SwapGroup;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * food 表映射，营养成分均为每 100g 含量.
 *
 * @author wbh.
 * @since 2026/12/15 06:09:12.
 */
@Getter
@Setter
@Table("food")
public class FoodRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 食材业务编码，唯一键. */
  private String code;

  /** 食材名称. */
  private String name;

  /** 食材大类. */
  private FoodCategory category;

  /** 等值换菜分组. */
  private SwapGroup swapGroup;

  /** 能量，单位 kcal/100g. */
  private Integer energyKcal;

  /** 蛋白质，单位 g/100g. */
  private BigDecimal proteinG;

  /** 碳水化合物，单位 g/100g. */
  private BigDecimal carbsG;

  /** 脂肪，单位 g/100g. */
  private BigDecimal fatG;

  /** 膳食纤维，单位 g/100g. */
  private BigDecimal fiberG;

  /** 钠，单位 mg/100g. */
  private Integer sodiumMg;

  /** 升糖指数等级. */
  private GlycemicIndex glycemicIndex;

  /** 推荐单份克重，单位 g. */
  private Integer defaultGrams;

  /** 份量单位，如 拳、个、碗. */
  private String portionUnit;

  /** 每个份量单位约合的克重，单位 g. */
  private BigDecimal portionUnitGrams;

  /** 展示标签，逗号分隔. */
  private String tags;

  /** 放纵食物预警，普通食材为 null. */
  private FoodWarning warning;

  /** 自定义食材的所属用户 id；系统食材为 null. */
  private Long ownerUserId;

  /** 运营排序，越小越靠前；跨大类全局排序. */
  private Integer sortOrder;

  /** 是否在食材库中展示. */
  private Boolean enabled;
}
