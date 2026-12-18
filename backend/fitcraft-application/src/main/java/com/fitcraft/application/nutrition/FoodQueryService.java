package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.nutrition.NutritionErrorCode;
import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.CommonErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 食材库查询用例.
 *
 * <p>食材库规模在百级，直接查库即可；出现真实性能问题前不加缓存（java-style §11）.
 *
 * @author wbh.
 * @since 2026/12/15 05:44:20.
 */
@Service
@RequiredArgsConstructor
public class FoodQueryService {

  /** 食材仓储. */
  private final FoodRepository foodRepository;

  /** 食材对象转换. */
  private final FoodAssembler foodAssembler;

  /**
   * 查询用户能看到的启用中食材：系统食材加上本人的自定义食材.
   *
   * @param userId 当前用户 id.
   * @param category 食材大类；为 null 时返回全部.
   * @return 食材视图列表.
   */
  public List<FoodVo> listFoods(Long userId, FoodCategory category) {
    return foodAssembler.toVos(foodRepository.findVisibleTo(userId, category));
  }

  /**
   * 预览一份食材的克重、份数与营养：按克重或按份数二选一，换算与营养都由领域模型计算.
   *
   * <p>已下架的旧版本自定义食材仍可预览，便于调整餐单里已有的记录.
   *
   * @param userId 当前用户 id.
   * @param query 食材编码与克重或份数.
   * @return 份量预览.
   * @throws BusinessException 克重与份数都没有或都提供时（400），食材不存在或是别人的自定义食材时（4002），份量超出范围时（4003）.
   */
  public PortionPreviewVo previewPortion(Long userId, FoodPortionQuery query) {
    if ((query.grams() == null) == (query.units() == null)) {
      throw new BusinessException(CommonErrorCode.PARAM_INVALID, "请提供克重或份数（二选一）");
    }
    Food food =
        foodRepository.findByCodes(List.of(query.foodCode())).stream()
            .filter(candidate -> candidate.isVisibleTo(userId))
            .findFirst()
            .orElseThrow(() -> new BusinessException(NutritionErrorCode.FOOD_NOT_FOUND));
    int grams = query.units() == null ? query.grams() : food.gramsForUnits(query.units());
    return foodAssembler.toPreviewVo(MealItem.of(food, grams));
  }
}
