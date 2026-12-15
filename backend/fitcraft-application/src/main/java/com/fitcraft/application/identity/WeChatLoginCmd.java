package com.fitcraft.application.identity;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 微信小程序登录入参.
 *
 * @author wbh.
 * @since 2026/12/15 05:31:18.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WeChatLoginCmd {

  /** 小程序 wx.login 返回的临时登录凭证. */
  @NotBlank(message = "登录 code 不能为空")
  private String code;
}
