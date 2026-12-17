package com.fitcraft.application.plan;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.nutrition.DietDay;
import com.fitcraft.domain.nutrition.DietDayRepository;
import com.fitcraft.domain.nutrition.DietWeek;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.plan.MealTemplate;
import com.fitcraft.domain.plan.MealTemplateItem;
import com.fitcraft.domain.plan.MealTemplateRepository;
import com.fitcraft.domain.plan.PlanErrorCode;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.plan.WeekMenu;
import com.fitcraft.domain.plan.WeekMenuPlanner;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 一周餐单与备餐清单查询用例：按执行中的方案与当前身体状况实时装配推荐餐单，再换入用户本周调整过的日子.
 *
 * <p>推荐餐单不落库；用户在饮食记录里调整过的日子按日期保存（{@link DietDayRepository}），一周餐单和备餐清单都按调整后的餐单展示与汇总.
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

  /** 饮食记录仓储，提供用户调整过的日子. */
  private final DietDayRepository dietDayRepository;

  /** 方案对象转换. */
  private final PlanAssembler planAssembler;

  /** 业务时钟，用于确定“本周”. */
  private final Clock clock;

  /**
   * 查看执行中方案的一周练吃日历与餐单.
   *
   * @param userId 当前用户 id.
   * @return 周一到周日 7 天.
   * @throws BusinessException 未建档（3001）或没有执行中的方案（6003）时.
   */
  public List<DayMenuVo> getWeekMenu(Long userId) {
    return planAssembler.toDayMenuVos(adjustedMenu(userId).days());
  }

  /**
   * 汇总一周备餐采购清单.
   *
   * @param userId 当前用户 id.
   * @return 按大类分组的备餐清单.
   * @throws BusinessException 未建档（3001）或没有执行中的方案（6003）时.
   */
  public List<PrepGroupVo> getPrepList(Long userId) {
    return planAssembler.toPrepGroupVos(adjustedMenu(userId).prepList());
  }

  /**
   * 按执行中的方案装配一周推荐餐单：模板与食材各批量查询一次.
   *
   * @param userId 用户 id.
   * @return 推荐餐单及其依据（身体档案、方案参数）.
   * @throws BusinessException 未建档（3001）或没有执行中的方案（6003）时.
   */
  public PlannedWeek loadPlannedWeek(Long userId) {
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
    WeekMenu menu = weekMenuPlanner.plan(plan.getSettings(), body, templates, foodsByCode);
    return new PlannedWeek(body, plan.getSettings(), menu);
  }

  /**
   * 推荐餐单换入用户本周调整过的日子.
   *
   * @param userId 用户 id.
   * @return 调整后的一周餐单.
   */
  private WeekMenu adjustedMenu(Long userId) {
    WeekMenu planned = loadPlannedWeek(userId).menu();
    DietWeek week = DietWeek.containing(LocalDate.now(clock));
    Map<DayOfWeek, List<Meal>> adjusted =
        dietDayRepository.findByUserIdBetween(userId, week.monday(), week.sunday()).stream()
            .collect(Collectors.toMap(day -> day.getDate().getDayOfWeek(), DietDay::getMeals));
    return planned.withAdjustedDays(adjusted);
  }
}
