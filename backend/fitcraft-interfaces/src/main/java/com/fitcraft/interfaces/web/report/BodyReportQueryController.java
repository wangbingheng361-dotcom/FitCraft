package com.fitcraft.interfaces.web.report;

import com.fitcraft.application.report.BodyReportQueryService;
import com.fitcraft.application.report.BodyReportVo;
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
 * 身体报告读接口.
 *
 * @author wbh.
 * @since 2026/12/17 17:45:05.
 */
@Tag(name = "身体报告")
@RestController
@RequestMapping("/api/v1/report")
@RequiredArgsConstructor
public class BodyReportQueryController {

  /** 身体报告查询. */
  private final BodyReportQueryService bodyReportQueryService;

  /**
   * 查看阶段身体报告：五维评分、体重与体脂变化、连续打卡与调整建议；未建档返回 3001，没有执行中的方案返回 6003.
   *
   * @param userId 当前用户 id.
   * @return 身体报告.
   */
  @Operation(summary = "查看阶段身体报告")
  @GetMapping("/body")
  public Result<BodyReportVo> getBodyReport(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(bodyReportQueryService.getReport(userId));
  }
}
