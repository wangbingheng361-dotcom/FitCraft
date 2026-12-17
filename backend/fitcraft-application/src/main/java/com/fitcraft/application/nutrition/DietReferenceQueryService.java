package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.CheatMealRescue;
import com.fitcraft.domain.nutrition.EatingOutGuideRepository;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodPortion;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.MealInspiration;
import com.fitcraft.domain.nutrition.MealInspirationRepository;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.nutrition.NutritionErrorCode;
import com.fitcraft.domain.nutrition.SmartSwapFinder;
import com.fitcraft.domain.shared.BusinessException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 饮食工具与参考数据查询用例：等值换菜、大餐对冲、餐食灵感、外食红绿灯.
 *
 * @author wbh.
 * @since 2026/12/17 03:55:00.
 */
@Service
@RequiredArgsConstructor
public class DietReferenceQueryService {

  /** 食材仓储. */
  private final FoodRepository foodRepository;

  /** 餐食灵感仓储. */
  private final MealInspirationRepository mealInspirationRepository;

  /** 外食指南仓储. */
  private final EatingOutGuideRepository eatingOutGuideRepository;

  /** 等值换菜领域服务. */
  private final SmartSwapFinder smartSwapFinder;

  /** 饮食对象转换. */
  private final DietAssembler dietAssembler;

  /**
   * 为一份食材找等值替换.
   *
   * @param userId 当前用户 id；候选含本人的自定义食材.
   * @param foodCode 要替换的食材编码.
   * @param grams 当前克重，单位 g.
   * @return 候选，最多 6 个.
   * @throws BusinessException 食材不存在（4002）或克重超出范围（4003）时.
   */
  public List<SwapOptionVo> findSwaps(Long userId, String foodCode, int grams) {
    Food food =
        foodRepository.findByCodes(List.of(foodCode)).stream()
            .filter(candidate -> candidate.isVisibleTo(userId))
            .findFirst()
            .orElseThrow(() -> new BusinessException(NutritionErrorCode.FOOD_NOT_FOUND));
    MealItem current = MealItem.of(food, grams);
    return dietAssembler.toSwapVos(
        smartSwapFinder.findSwaps(current, foodRepository.findVisibleTo(userId, null)));
  }

  /**
   * 计算大餐后的 48 小时温和对冲建议.
   *
   * @param excessKcal 估算的超出热量，单位 kcal；按 150~2000 计入.
   * @return 对冲建议.
   */
  public CheatMealRescueVo rescue(int excessKcal) {
    return dietAssembler.toRescueVo(CheatMealRescue.forExcess(excessKcal));
  }

  /**
   * 查询全部餐食灵感：食材批量查询一次.
   *
   * @return 灵感，按运营排序.
   */
  public List<MealInspirationVo> listInspirations() {
    List<MealInspiration> inspirations = mealInspirationRepository.findAll();
    List<String> codes =
        inspirations.stream()
            .flatMap(inspiration -> inspiration.portions().stream())
            .map(FoodPortion::foodCode)
            .distinct()
            .toList();
    Map<String, Food> foods =
        foodRepository.findByCodes(codes).stream()
            .collect(Collectors.toMap(Food::getCode, Function.identity()));
    return inspirations.stream()
        .map(inspiration -> dietAssembler.toInspirationVo(inspiration, inspiration.toMeal(foods)))
        .toList();
  }

  /**
   * 查询全部外食指南.
   *
   * @return 指南，按运营排序.
   */
  public List<EatingOutGuideVo> listEatingOutGuides() {
    return dietAssembler.toGuideVos(eatingOutGuideRepository.findAll());
  }
}
