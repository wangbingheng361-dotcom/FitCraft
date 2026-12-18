package com.fitcraft.interfaces.web.shared;

import com.fitcraft.domain.shared.CommonErrorCode;
import com.fitcraft.domain.shared.ErrorCode;

/**
 * JSON 接口统一响应体：HTTP 状态恒为 200（路由不存在除外），成功与否看 {@code code}.
 *
 * @param code 结果码，200 表示成功，其余见各上下文 ErrorCode.
 * @param msg 提示语，失败时可直接展示给用户.
 * @param data 业务数据，失败时为 null.
 * @param <T> 业务数据类型.
 * @author wbh.
 * @since 2026/12/15 06:33:05.
 */
public record Result<T>(int code, String msg, T data) {

  /**
   * 构造带数据的成功响应.
   *
   * @param data 业务数据.
   * @param <T> 业务数据类型.
   * @return 成功响应.
   */
  public static <T> Result<T> success(T data) {
    return new Result<>(
        CommonErrorCode.SUCCESS.getCode(), CommonErrorCode.SUCCESS.getDefaultMessage(), data);
  }

  /**
   * 构造无数据的成功响应.
   *
   * @return 成功响应.
   */
  public static Result<Void> success() {
    return success(null);
  }

  /**
   * 构造失败响应.
   *
   * @param errorCode 错误码.
   * @param msg 带业务上下文的提示语.
   * @param <T> 业务数据类型.
   * @return 失败响应.
   */
  public static <T> Result<T> fail(ErrorCode errorCode, String msg) {
    return new Result<>(errorCode.getCode(), msg, null);
  }
}
