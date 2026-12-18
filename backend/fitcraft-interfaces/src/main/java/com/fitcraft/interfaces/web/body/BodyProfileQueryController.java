package com.fitcraft.interfaces.web.body;

import com.fitcraft.application.body.BodyMetricsVo;
import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.application.body.BodyProfileVo;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 身体档案读接口.
 *
 * @author wbh.
 * @since 2026/12/15 06:41:50.
 */
@Tag(name = "身体档案")
@RestController
@RequestMapping("/api/v1/body")
@RequiredArgsConstructor
public class BodyProfileQueryController {

  /** 身体档案用例. */
  private final BodyProfileAppService bodyProfileAppService;

  /**
   * 查看当前用户的身体档案；未建档时返回 code=3001.
   *
   * @param userId 当前用户 id.
   * @return 档案.
   */
  @Operation(summary = "查看身体档案")
  @GetMapping("/profile")
  public Result<BodyProfileVo> getProfile(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(bodyProfileAppService.getProfile(userId));
  }

  /**
   * 查看当前用户的基础代谢指标；未建档时返回 code=3001.
   *
   * @param userId 当前用户 id.
   * @return 代谢指标.
   */
  @Operation(summary = "查看基础代谢指标")
  @GetMapping("/metrics")
  public Result<BodyMetricsVo> getMetrics(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(bodyProfileAppService.getMetrics(userId));
  }
}
