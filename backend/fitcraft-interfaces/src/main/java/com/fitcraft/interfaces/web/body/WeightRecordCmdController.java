package com.fitcraft.interfaces.web.body;

import com.fitcraft.application.body.RecordWeightCmd;
import com.fitcraft.application.body.WeightRecordAppService;
import com.fitcraft.application.body.WeightTrendVo;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 体重记录写接口.
 *
 * @author wbh.
 * @since 2026/12/17 17:45:24.
 */
@Tag(name = "身体档案")
@RestController
@RequestMapping("/api/v1/body")
@RequiredArgsConstructor
public class WeightRecordCmdController {

  /** 体重记录用例. */
  private final WeightRecordAppService weightRecordAppService;

  /**
   * 记录一次体重（可附带体脂率、腰围），同一天再次记录时整体覆盖；最新一次记录同步到身体档案.
   *
   * @param userId 当前用户 id.
   * @param cmd 记录日期与测量值.
   * @return 刷新后的体重趋势；未建档 3001，数值超出范围 3002，日期不在今天及之前 60 天内 3004.
   */
  @Operation(summary = "记录体重")
  @PostMapping("/weight-records")
  public Result<WeightTrendVo> recordWeight(
      @Parameter(hidden = true) @CurrentUser Long userId, @Valid @RequestBody RecordWeightCmd cmd) {
    return Result.success(weightRecordAppService.recordWeight(userId, cmd));
  }
}
