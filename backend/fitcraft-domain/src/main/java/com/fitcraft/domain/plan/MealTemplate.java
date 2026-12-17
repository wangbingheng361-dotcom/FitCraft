package com.fitcraft.domain.plan;

import java.util.List;
import java.util.Objects;

/**
 * 一日餐单模板：四餐的搭配与克重，同一种类有标准版与低钠版.
 *
 * @param kind 模板种类.
 * @param variant 模板版本.
 * @param items 模板食材，按餐次与运营排序排列.
 * @author wbh.
 * @since 2026/12/16 22:16:20.
 */
public record MealTemplate(
    MealTemplateKind kind, MealTemplateVariant variant, List<MealTemplateItem> items) {

  /** 校验种类与版本必填，食材做不可变拷贝. */
  public MealTemplate {
    Objects.requireNonNull(kind, "kind");
    Objects.requireNonNull(variant, "variant");
    items = List.copyOf(items);
  }
}
