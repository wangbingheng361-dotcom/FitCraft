package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 饮食营养上下文的错误码，号段 4xxx.
 *
 * @author wbh.
 * @since 2026/12/17 02:12:00.
 */
@Getter
@AllArgsConstructor
public enum NutritionErrorCode implements ErrorCode {
  /** 只能查看和调整本周（周一到周日）的餐单. */
  DATE_OUT_OF_WEEK(4001, "只能调整本周（周一到周日）的餐单"),
  /** 食材编码不存在或食材已下架. */
  FOOD_NOT_FOUND(4002, "食材不存在或已下架"),
  /** 克重或每餐食材数超出合理范围. */
  MEAL_OUT_OF_RANGE(4003, "餐单数据超出合理范围"),
  /** 该提醒没有可一键追加的食材. */
  FIX_NOT_APPLICABLE(4004, "该提醒没有可一键补充的食材"),
  /** 餐食灵感不存在. */
  INSPIRATION_NOT_FOUND(4005, "餐食灵感不存在或已下架");

  /** 对外错误码. */
  private final int code;

  /** 默认提示语. */
  private final String defaultMessage;
}
