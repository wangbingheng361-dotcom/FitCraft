package com.fitcraft.domain.body;

import com.fitcraft.domain.shared.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 身体档案上下文的错误码，号段 3xxx.
 *
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
@Getter
@AllArgsConstructor
public enum BodyErrorCode implements ErrorCode {
  /** 用户尚未填写身体档案，无法计算代谢与预算. */
  PROFILE_NOT_FOUND(3001, "请先完善身体档案"),
  /** 身高、体重、围度等测量值超出合理范围. */
  MEASUREMENT_OUT_OF_RANGE(3002, "身体数据超出合理范围"),
  /** 年龄超出代谢公式的适用范围. */
  AGE_OUT_OF_RANGE(3003, "年龄超出适用范围");

  /** 对外错误码. */
  private final int code;

  /** 默认提示语. */
  private final String defaultMessage;
}
