package com.fitcraft.application.plan;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 启用内置方案的入参.
 *
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivateTemplatePlanCmd {

  /** 内置方案编码，如 plan_gentle_cut. */
  @NotBlank(message = "方案编码不能为空")
  private String templateCode;
}
