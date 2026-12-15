package com.fitcraft.domain.shared;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 跨上下文的通用结果码，数值与前端 http 工具的约定保持一致.
 *
 * @author wbh.
 * @since 2026/12/15 04:44:49.
 */
@Getter
@AllArgsConstructor
public enum CommonErrorCode implements ErrorCode {
  /** 处理成功. */
  SUCCESS(200, "操作成功"),
  /** 请求参数缺失或格式错误. */
  PARAM_INVALID(400, "参数校验失败"),
  /** 未携带会话令牌或令牌已过期. */
  UNAUTHORIZED(401, "未登录或会话已失效"),
  /** 已登录但无权访问目标资源. */
  FORBIDDEN(403, "权限不足"),
  /** 请求的数据不存在. */
  DATA_NOT_FOUND(404, "数据不存在"),
  /** 未归类的系统异常，详情只进日志不返回给用户. */
  SYSTEM_ERROR(500, "系统繁忙，请稍后重试"),
  /** 未归类的业务失败，优先使用各上下文的具体错误码. */
  BUSINESS_FAILED(1000, "业务处理失败");

  /** 对外错误码. */
  private final int code;

  /** 默认提示语. */
  private final String defaultMessage;
}
