package com.fitcraft.domain.plan;

import com.fitcraft.domain.shared.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 减脂方案上下文的错误码，号段 6xxx.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
@Getter
@AllArgsConstructor
public enum PlanErrorCode implements ErrorCode {
  /** 内置方案不存在或已下架. */
  TEMPLATE_NOT_FOUND(6001, "方案不存在或已下架"),
  /** 方案存在红色拦截项，不允许启用. */
  PLAN_BLOCKED(6002, "方案未通过安全把关"),
  /** 用户还没有执行中的方案：前端引导去方案库. */
  NO_ACTIVE_PLAN(6003, "还没有启用减脂方案"),
  /** 热量缺口、减重速率、训练时长或排期超出合理范围. */
  SETTINGS_OUT_OF_RANGE(6004, "方案参数超出合理范围"),
  /** 每日打卡的数据（如饮水量）超出合理范围. */
  CHECK_IN_OUT_OF_RANGE(6005, "打卡数据超出合理范围");

  /** 对外错误码. */
  private final int code;

  /** 默认提示语. */
  private final String defaultMessage;
}
