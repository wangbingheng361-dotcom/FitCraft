package com.fitcraft.domain.training;

import com.fitcraft.domain.shared.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 训练上下文的错误码，号段 5xxx.
 *
 * @author wbh.
 * @since 2026/12/17 00:12:40.
 */
@Getter
@AllArgsConstructor
public enum TrainingErrorCode implements ErrorCode {
  /** 动作库里没有该训练类型的训练课. */
  ROUTINE_NOT_FOUND(5001, "训练课程暂未上线");

  /** 对外错误码. */
  private final int code;

  /** 默认提示语. */
  private final String defaultMessage;
}
