package com.fitcraft.interfaces.web.plan;

import com.fitcraft.application.plan.ActivePlanVo;
import com.fitcraft.application.plan.CustomPlanCmd;
import com.fitcraft.application.plan.DayMenuVo;
import com.fitcraft.application.plan.PlanAppService;
import com.fitcraft.application.plan.PlanCheckVo;
import com.fitcraft.application.plan.PlanTemplateQueryService;
import com.fitcraft.application.plan.PlanTemplateVo;
import com.fitcraft.application.plan.PrepGroupVo;
import com.fitcraft.application.plan.TodayAppService;
import com.fitcraft.application.plan.TodayVo;
import com.fitcraft.application.plan.WeekMenuQueryService;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 减脂方案读接口：方案库、执行中的方案、一周餐单、备餐清单、今日目标，以及不落库的自定义方案把关.
 *
 * @author wbh.
 * @since 2026/12/16 23:50:20.
 */
@Tag(name = "减脂方案")
@RestController
@RequestMapping("/api/v1/plan")
@RequiredArgsConstructor
public class PlanQueryController {

  /** 方案库查询用例. */
  private final PlanTemplateQueryService planTemplateQueryService;

  /** 方案用例. */
  private final PlanAppService planAppService;

  /** 一周餐单查询用例. */
  private final WeekMenuQueryService weekMenuQueryService;

  /** 今日用例. */
  private final TodayAppService todayAppService;

  /**
   * 查询方案库.
   *
   * @param userId 当前用户 id，用于按档案预览.
   * @return 上架中的内置方案，含参数与分周阶段.
   */
  @Operation(summary = "方案库")
  @GetMapping("/templates")
  public Result<List<PlanTemplateVo>> listTemplates(
      @Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(planTemplateQueryService.listTemplates(userId));
  }

  /**
   * 查看执行中的方案.
   *
   * @param userId 当前用户 id.
   * @return 执行中的方案；没有时返回 6003.
   */
  @Operation(summary = "执行中的方案")
  @GetMapping("/active")
  public Result<ActivePlanVo> getActivePlan(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(planAppService.getActivePlan(userId));
  }

  /**
   * 查看执行中方案的一周练吃日历与餐单.
   *
   * @param userId 当前用户 id.
   * @return 周一到周日 7 天.
   */
  @Operation(summary = "一周餐单")
  @GetMapping("/active/week-menu")
  public Result<List<DayMenuVo>> getWeekMenu(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(weekMenuQueryService.getWeekMenu(userId));
  }

  /**
   * 汇总一周备餐采购清单.
   *
   * @param userId 当前用户 id.
   * @return 按大类分组的清单.
   */
  @Operation(summary = "备餐清单")
  @GetMapping("/active/prep-list")
  public Result<List<PrepGroupVo>> getPrepList(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(weekMenuQueryService.getPrepList(userId));
  }

  /**
   * 查看今日目标与状态；尚未启用方案时按默认参数计算.
   *
   * @param userId 当前用户 id.
   * @return 今日视图.
   */
  @Operation(summary = "今日目标")
  @GetMapping("/today")
  public Result<TodayVo> getToday(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(todayAppService.getToday(userId));
  }

  /**
   * 对自定义方案做安全把关；只计算不保存，参数较多所以用 POST 请求体传递.
   *
   * @param userId 当前用户 id.
   * @param cmd 自定义方案参数.
   * @return 把关结果.
   */
  @Operation(summary = "自定义方案安全把关")
  @PostMapping("/custom/check")
  public Result<PlanCheckVo> checkCustomPlan(
      @Parameter(hidden = true) @CurrentUser Long userId, @Valid @RequestBody CustomPlanCmd cmd) {
    return Result.success(planAppService.checkCustomPlan(userId, cmd));
  }
}
