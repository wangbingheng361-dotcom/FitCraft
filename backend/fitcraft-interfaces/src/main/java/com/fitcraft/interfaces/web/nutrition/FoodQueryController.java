package com.fitcraft.interfaces.web.nutrition;

import com.fitcraft.application.nutrition.FoodQueryService;
import com.fitcraft.application.nutrition.FoodVo;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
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
}
