package com.fitcraft.infrastructure.wechat;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * jscode2session 接口响应；session_key 不在此映射，系统不保存也不记录它.
 *
 * @param openId 用户 openid.
 * @param unionId 用户 unionid，未绑定开放平台时为 null.
 * @param errCode 错误码，成功时为 null 或 0.
 * @param errMsg 错误信息.
 * @author wbh.
 * @since 2026/12/15 06:13:27.
 */
public record Code2SessionResponse(
    @JsonProperty("openid") String openId,
    @JsonProperty("unionid") String unionId,
    @JsonProperty("errcode") Integer errCode,
    @JsonProperty("errmsg") String errMsg) {

  /**
   * 判断是否成功换取到 openid.
   *
   * @return 无错误码且 openid 非空时返回 true.
   */
  public boolean isSuccess() {
    return (errCode == null || errCode == 0) && openId != null;
  }
}
