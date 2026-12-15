package com.fitcraft.domain.shared;

import java.io.Serial;
import lombok.Getter;

/**
 * 业务预期内的失败：用户可以通过修改输入或操作纠正，由接口层统一转换为失败响应.
 *
 * <p>系统级异常（网络、配置、程序错误）不得包装成本异常，交给全局异常处理记录堆栈.
 *
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
@Getter
public class BusinessException extends RuntimeException {

  /** 序列化版本号. */
  @Serial private static final long serialVersionUID = 1L;

  /** 失败对应的错误码. */
  private final transient ErrorCode errorCode;

  /**
   * 使用错误码的默认提示语创建异常.
   *
   * @param errorCode 错误码.
   */
  public BusinessException(ErrorCode errorCode) {
    this(errorCode, errorCode.getDefaultMessage());
  }

  /**
   * 使用带业务上下文的提示语创建异常.
   *
   * @param errorCode 错误码.
   * @param message 带业务上下文（字段、取值、单号等）的提示语.
   */
  public BusinessException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }
}
