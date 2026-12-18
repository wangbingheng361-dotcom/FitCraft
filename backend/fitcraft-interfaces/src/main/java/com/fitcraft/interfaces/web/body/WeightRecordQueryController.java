package com.fitcraft.interfaces.web.body;

import com.fitcraft.application.body.WeightRecordAppService;
import com.fitcraft.application.body.WeightTrendVo;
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
 * 体重趋势读接口.
 *
 * @author wbh.
 * @since 2026/12/17 17:45:24.
 */
@Tag(name = "身体档案")
@RestController
@RequestMapping("/api/v1/body")
@RequiredArgsConstructor
public class WeightRecordQueryController {

  /** 体重记录用例. */
  private final WeightRecordAppService weightRecordAppService;

  /**
   * 查看体重趋势：建档、当前、目标体重与最近 90 天的记录；未建档时返回 3001.
   *
   * @param userId 当前用户 id.
   * @return 体重趋势.
   */
  @Operation(summary = "查看体重趋势")
  @GetMapping("/weight-trend")
  public Result<WeightTrendVo> getWeightTrend(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(weightRecordAppService.getTrend(userId));
  }
}
