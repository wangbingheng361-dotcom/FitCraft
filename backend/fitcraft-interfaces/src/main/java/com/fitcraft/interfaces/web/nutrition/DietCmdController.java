package com.fitcraft.interfaces.web.nutrition;

import com.fitcraft.application.nutrition.CopyDietDayCmd;
import com.fitcraft.application.nutrition.DietDayAppService;
import com.fitcraft.application.nutrition.DietDayVo;
import com.fitcraft.application.nutrition.SaveDietDayCmd;
import com.fitcraft.domain.nutrition.DietAlertCode;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 饮食记录写接口：整体保存某天的餐单、套用餐食灵感、一键补足、复制到他日、恢复方案推荐.
 *
 * @author wbh.
 * @since 2026/12/17 04:22:00.
 */
@Tag(name = "饮食记录")
@RestController
@RequestMapping("/api/v1/diet/days/{date}")
@RequiredArgsConstructor
public class DietCmdController {

  /** 饮食记录用例. */
  private final DietDayAppService dietDayAppService;

  /**
   * 整体保存某一天的餐单：加菜、删菜、调整克重、换菜都在前端改好后提交.
   *
   * @param userId 当前用户 id.
   * @param date 日期（yyyy-MM-dd），须在本周内.
   * @param cmd 各餐食材.
   * @return 保存后的饮食记录；日期不在本周 4001，食材不存在 4002，克重超出范围 4003.
   */
  @Operation(summary = "保存某天的餐单")
  @PutMapping
  public Result<DietDayVo> saveDay(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @Valid @RequestBody SaveDietDayCmd cmd) {
    return Result.success(dietDayAppService.saveDay(userId, date, cmd));
  }

  /**
   * 用餐食灵感替换对应餐次的食材.
   *
   * @param userId 当前用户 id.
   * @param date 日期（yyyy-MM-dd），须在本周内.
   * @param code 灵感编码.
   * @return 保存后的饮食记录；灵感不存在返回 4005.
   */
  @Operation(summary = "套用餐食灵感")
  @PostMapping("/inspirations/{code}")
  public Result<DietDayVo> applyInspiration(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @PathVariable String code) {
    return Result.success(dietDayAppService.applyInspiration(userId, date, code));
  }

  /**
   * 按把关提醒一键追加食材.
   *
   * @param userId 当前用户 id.
   * @param date 日期（yyyy-MM-dd），须在本周内.
   * @param alertCode 提醒种类，如 BELOW_BMR.
   * @return 保存后的饮食记录；该提醒没有可追加的食材返回 4004.
   */
  @Operation(summary = "一键补足")
  @PostMapping("/fixes/{alertCode}")
  public Result<DietDayVo> applyFix(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @PathVariable DietAlertCode alertCode) {
    return Result.success(dietDayAppService.applyFix(userId, date, alertCode));
  }

  /**
   * 把这一天当前生效的餐单复制到本周另一天.
   *
   * @param userId 当前用户 id.
   * @param date 来源日期（yyyy-MM-dd），须在本周内.
   * @param cmd 目标日期.
   * @return 目标日期保存后的饮食记录.
   */
  @Operation(summary = "复制到他日")
  @PostMapping("/copy")
  public Result<DietDayVo> copyDay(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @Valid @RequestBody CopyDietDayCmd cmd) {
    return Result.success(dietDayAppService.copyDay(userId, date, cmd));
  }

  /**
   * 恢复这一天为方案推荐餐单.
   *
   * @param userId 当前用户 id.
   * @param date 日期（yyyy-MM-dd），须在本周内.
   * @return 恢复后的饮食记录.
   */
  @Operation(summary = "恢复方案推荐")
  @PostMapping("/reset")
  public Result<DietDayVo> resetDay(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
    return Result.success(dietDayAppService.resetDay(userId, date));
  }
}
