package com.fitcraft.interfaces.web.shared;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.CommonErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理：把异常统一转换为 {@link Result}；系统异常记录完整堆栈，只向用户返回通用提示.
 *
 * @author wbh.
 * @since 2026/12/15 06:33:05.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  /**
   * 业务预期内的失败，按 warn 记录.
   *
   * @param e 业务异常.
   * @param request 当前请求.
   * @return 失败响应.
   */
  @ExceptionHandler(BusinessException.class)
  public Result<Void> handleBusiness(BusinessException e, HttpServletRequest request) {
    log.warn(
        "业务失败, uri={}, code={}, msg={}",
        request.getRequestURI(),
        e.getErrorCode().getCode(),
        e.getMessage());
    return Result.fail(e.getErrorCode(), e.getMessage());
  }

  /**
   * 请求体字段校验失败，返回第一个字段错误.
   *
   * @param e 校验异常.
   * @return 失败响应.
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public Result<Void> handleBodyInvalid(MethodArgumentNotValidException e) {
    FieldError fieldError = e.getBindingResult().getFieldError();
    String msg =
        fieldError == null
            ? CommonErrorCode.PARAM_INVALID.getDefaultMessage()
            : fieldError.getDefaultMessage();
    return Result.fail(CommonErrorCode.PARAM_INVALID, msg);
  }

  /**
   * 方法参数（路径、查询参数）校验失败.
   *
   * @param e 校验异常.
   * @return 失败响应.
   */
  @ExceptionHandler(HandlerMethodValidationException.class)
  public Result<Void> handleMethodInvalid(HandlerMethodValidationException e) {
    String msg =
        e.getAllErrors().stream()
            .findFirst()
            .map(error -> error.getDefaultMessage())
            .orElse(CommonErrorCode.PARAM_INVALID.getDefaultMessage());
    return Result.fail(CommonErrorCode.PARAM_INVALID, msg);
  }

  /**
   * 查询参数类型不匹配，如枚举取值不存在.
   *
   * @param e 类型不匹配异常.
   * @return 失败响应.
   */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
    return Result.fail(CommonErrorCode.PARAM_INVALID, "参数类型不匹配: " + e.getName());
  }

  /**
   * 缺少必填的查询参数.
   *
   * @param e 缺参异常.
   * @return 失败响应.
   */
  @ExceptionHandler(MissingServletRequestParameterException.class)
  public Result<Void> handleMissingParameter(MissingServletRequestParameterException e) {
    return Result.fail(CommonErrorCode.PARAM_INVALID, "缺少参数: " + e.getParameterName());
  }

  /**
   * 请求体无法解析，如 JSON 语法错误或枚举取值不存在.
   *
   * @param e 解析异常.
   * @return 失败响应.
   */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public Result<Void> handleNotReadable(HttpMessageNotReadableException e) {
    log.debug("请求体解析失败", e);
    return Result.fail(CommonErrorCode.PARAM_INVALID, "请求体格式错误");
  }

  /**
   * 请求路径不存在，HTTP 状态返回 404.
   *
   * @param e 资源不存在异常.
   * @return 失败响应.
   */
  @ExceptionHandler(NoResourceFoundException.class)
  @ResponseStatus(HttpStatus.NOT_FOUND)
  public Result<Void> handleNoResource(NoResourceFoundException e) {
    return Result.fail(CommonErrorCode.DATA_NOT_FOUND, "请求路径不存在: " + e.getResourcePath());
  }

  /**
   * 唯一键冲突，通常是重复提交.
   *
   * @param e 唯一键冲突异常.
   * @param request 当前请求.
   * @return 失败响应.
   */
  @ExceptionHandler(DuplicateKeyException.class)
  public Result<Void> handleDuplicateKey(DuplicateKeyException e, HttpServletRequest request) {
    log.warn("唯一键冲突, uri={}", request.getRequestURI(), e);
    return Result.fail(CommonErrorCode.BUSINESS_FAILED, "数据已存在，请勿重复提交");
  }

  /**
   * 未预期的系统异常：记录完整堆栈，向用户只返回通用提示.
   *
   * @param e 系统异常.
   * @param request 当前请求.
   * @return 失败响应.
   */
  @ExceptionHandler(Exception.class)
  public Result<Void> handleUnexpected(Exception e, HttpServletRequest request) {
    log.error("系统异常, uri={}", request.getRequestURI(), e);
    return Result.fail(
        CommonErrorCode.SYSTEM_ERROR, CommonErrorCode.SYSTEM_ERROR.getDefaultMessage());
  }
}
