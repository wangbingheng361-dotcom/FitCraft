package com.fitcraft.interfaces.web.nutrition;

import com.fitcraft.application.nutrition.FoodPortionQuery;
import com.fitcraft.application.nutrition.FoodQueryService;
import com.fitcraft.application.nutrition.FoodVo;
import com.fitcraft.application.nutrition.PortionPreviewVo;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 食材库读接口.
 *
 * @author wbh.
 * @since 2026/12/15 06:41:50.
 */
@Tag(name = "食材库")
@RestController
@RequestMapping("/api/v1/foods")
@RequiredArgsConstructor
public class FoodQueryController {

  /** 食材查询用例. */
  private final FoodQueryService foodQueryService;

  /**
   * 查询食材库：系统食材加上本人的自定义食材（custom 为 true，排在最前）.
   *
   * @param userId 当前用户 id.
   * @param category 食材大类，不传返回全部.
   * @return 食材列表.
   */
  @Operation(summary = "查询食材库")
  @GetMapping
  public Result<List<FoodVo>> listFoods(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @RequestParam(required = false) FoodCategory category) {
    return Result.success(foodQueryService.listFoods(userId, category));
  }

  /**
   * 预览一份食材的克重、份数与营养，调整份量时实时展示.
   *
   * @param userId 当前用户 id.
   * @param code 食材编码.
   * @param grams 克重，单位 g；与 units 二选一.
   * @param units 份数，按半份调整；与 grams 二选一.
   * @return 份量预览.
   */
  @Operation(summary = "预览份量：按克重或份数换算营养")
  @GetMapping("/{code}/portion")
  public Result<PortionPreviewVo> previewPortion(
      @Parameter(hidden = true) @CurrentUser Long userId,
      @PathVariable String code,
      @RequestParam(required = false) Integer grams,
      @RequestParam(required = false) BigDecimal units) {
    return Result.success(
        foodQueryService.previewPortion(userId, new FoodPortionQuery(code, grams, units)));
  }
}
