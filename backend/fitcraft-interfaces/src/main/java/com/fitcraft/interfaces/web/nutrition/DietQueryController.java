package com.fitcraft.interfaces.web.nutrition;

import com.fitcraft.application.nutrition.CheatMealRescueVo;
import com.fitcraft.application.nutrition.DietDayAppService;
import com.fitcraft.application.nutrition.DietDayVo;
import com.fitcraft.application.nutrition.DietReferenceQueryService;
import com.fitcraft.application.nutrition.DietWeekVo;
import com.fitcraft.application.nutrition.EatingOutGuideVo;
import com.fitcraft.application.nutrition.MealInspirationVo;
import com.fitcraft.application.nutrition.SwapOptionVo;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 饮食记录读接口：本周饮食周历、某天的餐单与评分、等值换菜、大餐对冲、餐食灵感、外食红绿灯.
 *
 * @author wbh.
 * @since 2026/12/17 04:22:00.
 */
@Tag(name = "饮食记录")
@RestController
@RequestMapping("/api/v1/diet")
@RequiredArgsConstructor
public class DietQueryController {

  /** 饮食记录用例. */
  private final DietDayAppService dietDayAppService;

  /** 饮食工具与参考数据查询. */
  private final DietReferenceQueryService dietReferenceQueryService;

  /**
   * 查看本周（周一到周日）每天的饮食评分与状态.
   *
   * @param userId 当前用户 id.
   * @return 本周饮食周历；未建档返回 3001，没有执行中的方案返回 6003.
   */
  @Operation(summary = "本周饮食周历")
  @GetMapping("/week")
  public Result<DietWeekVo> getWeek(@Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(dietDayAppService.getWeek(userId));
  }

  /**
   * 查看某一天的餐单与评分；没有调整过时为方案推荐餐单.
   *
   * @param userId 当前用户 id.
   * @param date 日期（yyyy-MM-dd），须在本周内.
   * @return 饮食记录；日期不在本周返回 4001.
   */
  @Operation(summary = "某天的饮食记录")
  @GetMapping("/days/{date}")
  public Result<DietDayVo> getDay(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
    return Result.success(dietDayAppService.getDay(userId, date));
  }

  /**
   * 为一份食材找等值替换.
   *
   * @param userId 当前用户 id，候选含本人的自定义食材.
   * @param foodCode 要替换的食材编码.
   * @param grams 当前克重，单位 g.
   * @return 最多 6 个候选；食材不存在返回 4002，克重超出范围返回 4003.
   */
  @Operation(summary = "等值换菜候选")
  @GetMapping("/swaps")
  public Result<List<SwapOptionVo>> findSwaps(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @RequestParam String foodCode,
      @RequestParam int grams) {
    return Result.success(dietReferenceQueryService.findSwaps(userId, foodCode, grams));
  }

  /**
   * 计算大餐后的 48 小时温和对冲建议.
   *
   * @param excessKcal 估算的超出热量，单位 kcal，按 150~2000 计入.
   * @return 对冲建议.
   */
  @Operation(summary = "大餐对冲建议")
  @GetMapping("/rescue")
  public Result<CheatMealRescueVo> rescue(@RequestParam int excessKcal) {
    return Result.success(dietReferenceQueryService.rescue(excessKcal));
  }

  /**
   * 查询全部场景餐食灵感.
   *
   * @return 餐食灵感.
   */
  @Operation(summary = "餐食灵感")
  @GetMapping("/inspirations")
  public Result<List<MealInspirationVo>> listInspirations() {
    return Result.success(dietReferenceQueryService.listInspirations());
  }

  /**
   * 查询外食点单红绿灯指南.
   *
   * @return 外食指南.
   */
  @Operation(summary = "外食红绿灯")
  @GetMapping("/eating-out-guides")
  public Result<List<EatingOutGuideVo>> listEatingOutGuides() {
    return Result.success(dietReferenceQueryService.listEatingOutGuides());
  }
}
