package com.fitcraft.interfaces.web.plan;

import com.fitcraft.application.plan.ActivateTemplatePlanCmd;
import com.fitcraft.application.plan.ActivePlanVo;
import com.fitcraft.application.plan.CustomPlanCmd;
import com.fitcraft.application.plan.PlanAppService;
import com.fitcraft.application.plan.TodayAppService;
import com.fitcraft.application.plan.TodayVo;
import com.fitcraft.application.plan.UpdateSleepCmd;
import com.fitcraft.application.plan.UpdateTodayStatusCmd;
import com.fitcraft.application.plan.UpdateWaterCmd;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 减脂方案写接口：启用内置或自定义方案、结束方案、更新今日状态与训练打卡.
 *
 * @author wbh.
 * @since 2026/12/16 23:52:40.
 */
@Tag(name = "减脂方案")
@RestController
@RequestMapping("/api/v1/plan")
@RequiredArgsConstructor
public class PlanCmdController {

  /** 方案用例. */
  private final PlanAppService planAppService;

  /** 今日用例. */
  private final TodayAppService todayAppService;

  /**
   * 启用内置方案；已有方案时切换并从今天重新开始.
   *
   * @param userId 当前用户 id.
   * @param cmd 启用入参.
   * @return 执行中的方案；未通过安全把关时返回 6002.
   */
  @Operation(summary = "启用内置方案")
  @PostMapping("/active/template")
  public Result<ActivePlanVo> activateTemplate(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @Valid @RequestBody ActivateTemplatePlanCmd cmd) {
    return Result.success(planAppService.activateTemplate(userId, cmd));
  }

  /**
   * 启用自定义方案；已有方案时切换并从今天重新开始.
   *
   * @param userId 当前用户 id.
   * @param cmd 自定义方案参数.
   * @return 执行中的方案；未通过安全把关时返回 6002.
   */
  @Operation(summary = "启用自定义方案")
  @PostMapping("/active/custom")
  public Result<ActivePlanVo> activateCustom(
      @Parameter(hidden = true) @CurrentUser Long userId, @Valid @RequestBody CustomPlanCmd cmd) {
    return Result.success(planAppService.activateCustom(userId, cmd));
  }

  /**
   * 结束执行中的方案.
   *
   * @param userId 当前用户 id.
   * @return 空结果.
   */
  @Operation(summary = "结束方案")
  @PostMapping("/active/end")
  public Result<Void> endPlan(@Parameter(hidden = true) @CurrentUser Long userId) {
    planAppService.endPlan(userId);
    return Result.success();
  }

  /**
   * 更新今日身体状态与训练打卡，整体覆盖当天记录.
   *
   * @param userId 当前用户 id.
   * @param cmd 今日状态入参.
   * @return 重新计算后的今日视图.
   */
  @Operation(summary = "更新今日状态")
  @PutMapping("/today/status")
  public Result<TodayVo> updateTodayStatus(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @Valid @RequestBody UpdateTodayStatusCmd cmd) {
    return Result.success(todayAppService.updateStatus(userId, cmd));
  }

  /**
   * 记录今日饮水量，整体覆盖当天的饮水量.
   *
   * @param userId 当前用户 id.
   * @param cmd 当日饮水量.
   * @return 刷新后的今日视图；超出 0~5000ml 时返回 6005.
   */
  @Operation(summary = "记录今日饮水")
  @PutMapping("/today/water")
  public Result<TodayVo> updateTodayWater(
      @Parameter(hidden = true) @CurrentUser Long userId, @Valid @RequestBody UpdateWaterCmd cmd) {
    return Result.success(todayAppService.recordWater(userId, cmd));
  }

  /**
   * 记录昨晚睡眠时长，整体覆盖今天记录的睡眠.
   *
   * @param userId 当前用户 id.
   * @param cmd 睡眠时长.
   * @return 刷新后的今日视图；超出 0~16 小时时返回 6005.
   */
  @Operation(summary = "记录昨晚睡眠")
  @PutMapping("/today/sleep")
  public Result<TodayVo> updateTodaySleep(
      @Parameter(hidden = true) @CurrentUser Long userId, @Valid @RequestBody UpdateSleepCmd cmd) {
    return Result.success(todayAppService.recordSleep(userId, cmd));
  }
}
