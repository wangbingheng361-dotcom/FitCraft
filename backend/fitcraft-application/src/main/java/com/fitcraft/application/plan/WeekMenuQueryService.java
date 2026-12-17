package com.fitcraft.application.plan;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.plan.MealTemplate;
import com.fitcraft.domain.plan.MealTemplateItem;
import com.fitcraft.domain.plan.MealTemplateRepository;
import com.fitcraft.domain.plan.PlanErrorCode;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.plan.WeekMenu;
import com.fitcraft.domain.plan.WeekMenuPlanner;
import com.fitcraft.domain.shared.BusinessException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 一周餐单与备餐清单查询用例：按执行中的方案与当前身体状况实时装配，不落库.
 *
 * <p>饮食记录上线后，用户调整过的餐单再落库；在此之前餐单完全由方案和档案决定.
 *
 * @author wbh.
 * @since 2026/12/16 23:22:50.
 */
@Service
@RequiredArgsConstructor
public class WeekMenuQueryService {

  /** 身体档案用例，提供身体状况. */
  private final BodyProfileAppService bodyProfileAppService;

  /** 用户方案仓储. */
  private final UserPlanRepository userPlanRepository;

  /** 餐单模板仓储. */
  private final MealTemplateRepository mealTemplateRepository;

  /** 食材仓储. */
  private final FoodRepository foodRepository;

  /** 一周餐单装配领域服务. */
  private final WeekMenuPlanner weekMenuPlanner;

  /** 方案对象转换. */
  private final PlanAssembler planAssembler;

  /**
   * 查看执行中方案的一周练吃日历与餐单.
   *
   * @param userId 当前用户 id.
   * @return 周一到周日 7 天.
   * @throws BusinessException 未建档（3001）或没有执行中的方案（6003）时.
   */
  public List<DayMenuVo> getWeekMenu(Long userId) {
    return planAssembler.toDayMenuVos(buildMenu(userId).days());
  }

  /**
   * 汇总一周备餐采购清单.
   *
   * @param userId 当前用户 id.
   * @return 按大类分组的备餐清单.
   * @throws BusinessException 未建档（3001）或没有执行中的方案（6003）时.
   */
  public List<PrepGroupVo> getPrepList(Long userId) {
    return planAssembler.toPrepGroupVos(buildMenu(userId).prepList());
  }

  /**
   * 装配一周餐单：模板与食材各批量查询一次.
   *
   * @param userId 用户 id.
   * @return 一周餐单.
   */
  private WeekMenu buildMenu(Long userId) {
    BodySnapshot body = bodyProfileAppService.loadSnapshot(userId);
    UserPlan plan =
        userPlanRepository
            .findByUserId(userId)
            .filter(UserPlan::isActive)
            .orElseThrow(() -> new BusinessException(PlanErrorCode.NO_ACTIVE_PLAN));
    List<MealTemplate> templates = mealTemplateRepository.findAll();
    Set<String> foodCodes =
        templates.stream()
            .flatMap(template -> template.items().stream())
            .map(MealTemplateItem::foodCode)
            .collect(Collectors.toSet());
    Map<String, Food> foodsByCode =
        foodRepository.findByCodes(foodCodes).stream()
            .collect(Collectors.toMap(Food::getCode, Function.identity()));
    return weekMenuPlanner.plan(plan.getSettings(), body, templates, foodsByCode);
  }
}
