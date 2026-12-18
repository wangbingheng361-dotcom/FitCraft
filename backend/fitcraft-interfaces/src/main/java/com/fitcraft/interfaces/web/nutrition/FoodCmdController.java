package com.fitcraft.interfaces.web.nutrition;

import com.fitcraft.application.nutrition.CustomFoodAppService;
import com.fitcraft.application.nutrition.FoodVo;
import com.fitcraft.application.nutrition.SaveCustomFoodCmd;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 自定义食材写接口：只操作当前用户自己的食材.
 *
 * @author wbh.
 * @since 2026/12/17 17:09:09.
 */
@Tag(name = "食材库")
@RestController
@RequestMapping("/api/v1/foods/custom")
@RequiredArgsConstructor
public class FoodCmdController {

  /** 自定义食材用例. */
  private final CustomFoodAppService customFoodAppService;

  /**
   * 添加自定义食材.
   *
   * @param userId 当前用户 id.
   * @param cmd 食材内容，每 100g 的营养成分.
   * @return 保存后的食材；内容超出范围返回 4006，数量已达上限返回 4007，重名返回 4008.
   */
  @Operation(summary = "添加自定义食材")
  @PostMapping
  public Result<FoodVo> create(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @Valid @RequestBody SaveCustomFoodCmd cmd) {
    return Result.success(customFoodAppService.create(userId, cmd));
  }

  /**
   * 修改自定义食材：保存为新版本，返回的食材编码与原来不同；已记录的餐单保持原来的数据.
   *
   * @param userId 当前用户 id.
   * @param code 要修改的食材编码.
   * @param cmd 新的食材内容.
   * @return 新版本的食材；不是本人的食材返回 4002.
   */
  @Operation(summary = "修改自定义食材（生成新版本）")
  @PostMapping("/{code}/revise")
  public Result<FoodVo> revise(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @PathVariable String code,
      @Valid @RequestBody SaveCustomFoodCmd cmd) {
    return Result.success(customFoodAppService.revise(userId, code, cmd));
  }

  /**
   * 删除自定义食材：从食材列表移除，已记录的餐单不受影响.
   *
   * @param userId 当前用户 id.
   * @param code 食材编码.
   * @return 成功响应；不是本人的食材返回 4002.
   */
  @Operation(summary = "删除自定义食材")
  @DeleteMapping("/{code}")
  public Result<Void> delete(
      @Parameter(hidden = true) @CurrentUser Long userId, @PathVariable String code) {
    customFoodAppService.delete(userId, code);
    return Result.success();
  }
}
