package com.fitcraft.application.nutrition;

import com.fitcraft.application.plan.PlannedWeek;
import com.fitcraft.application.plan.WeekMenuQueryService;
import com.fitcraft.domain.nutrition.DietAlertCode;
import com.fitcraft.domain.nutrition.DietDay;
import com.fitcraft.domain.nutrition.DietDayRepository;
import com.fitcraft.domain.nutrition.DietEvaluator;
import com.fitcraft.domain.nutrition.DietFixCalculator;
import com.fitcraft.domain.nutrition.DietTargets;
import com.fitcraft.domain.nutrition.DietWeek;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodPortion;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.Meal;
import com.fitcraft.domain.nutrition.MealInspiration;
import com.fitcraft.domain.nutrition.MealInspirationRepository;
import com.fitcraft.domain.nutrition.MealItem;
import com.fitcraft.domain.nutrition.NutritionErrorCode;
import com.fitcraft.domain.plan.DailyCheckIn;
import com.fitcraft.domain.plan.DailyCheckInRepository;
import com.fitcraft.domain.plan.DayCondition;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.DayTargets;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 饮食记录用例：查看本周每天的餐单与评分，加删菜、调整克重、换菜、套用灵感、一键补足、复制到他日、恢复方案推荐.
 *
 * <p>没有调整过的日子沿用方案推荐餐单；第一次调整时把推荐餐单落库再修改，之后整体覆盖. 每天的目标按当天打卡的身体状态与训练完成情况计算，没有打卡按计划计算，与原型一致.
 *
 * @author wbh.
 * @since 2026/12/17 03:55:00.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DietDayAppService {

  /** 周餐单用例，提供方案推荐餐单及其依据. */
  private final WeekMenuQueryService weekMenuQueryService;

  /** 每日打卡仓储，提供当天的身体状态与训练完成情况. */
  private final DailyCheckInRepository dailyCheckInRepository;

  /** 饮食记录仓储. */
  private final DietDayRepository dietDayRepository;

  /** 食材仓储. */
  private final FoodRepository foodRepository;

  /** 餐食灵感仓储. */
  private final MealInspirationRepository mealInspirationRepository;

  /** 每日目标领域服务. */
  private final DayTargetCalculator dayTargetCalculator;

  /** 饮食评分领域服务. */
  private final DietEvaluator dietEvaluator;

  /** 一键补足份量计算. */
  private final DietFixCalculator dietFixCalculator;

  /** 饮食对象转换. */
  private final DietAssembler dietAssembler;

  /** 业务时钟，用于确定“今天”与“本周”. */
  private final Clock clock;

  /**
   * 查看本周（周一到周日）每天的评分与状态.
   *
   * @param userId 当前用户 id.
   * @return 本周饮食周历.
   * @throws BusinessException 未建档（3001）或没有执行中的方案（6003）时.
   */
  public DietWeekVo getWeek(Long userId) {
    LocalDate today = LocalDate.now(clock);
    DietWeek week = DietWeek.containing(today);
    PlannedWeek planned = weekMenuQueryService.loadPlannedWeek(userId);
    Map<LocalDate, DailyCheckIn> checkIns =
        dailyCheckInRepository.findByUserIdBetween(userId, week.monday(), week.sunday()).stream()
            .collect(Collectors.toMap(DailyCheckIn::getDate, Function.identity()));
    List<DietDaySummaryVo> days =
        weekStates(userId, planned, checkIns, today).stream()
            .map(dietAssembler::toSummaryVo)
            .toList();
    return new DietWeekVo(today, days);
  }

  /**
   * 计算本周（周一到周日）每天的目标、生效餐单与评分，供饮食周历与身体报告使用.
   *
   * @param userId 当前用户 id.
   * @param planned 方案推荐餐单及其依据.
   * @param checkIns 按日期索引的打卡，可以多于本周；没有打卡的日子按计划计算.
   * @param today 今天.
   * @return 本周 7 天的计算结果，按日期排列.
   */
  public List<DietDayState> weekStates(
      Long userId, PlannedWeek planned, Map<LocalDate, DailyCheckIn> checkIns, LocalDate today) {
    DietWeek week = DietWeek.containing(today);
    Map<LocalDate, DietDay> saved =
        dietDayRepository.findByUserIdBetween(userId, week.monday(), week.sunday()).stream()
            .collect(Collectors.toMap(DietDay::getDate, Function.identity()));
    return week.dates().stream()
        .map(date ->
            state(
                planned,
                date,
                today,
                Optional.ofNullable(checkIns.get(date)),
                Optional.ofNullable(saved.get(date))))
        .toList();
  }

  /**
   * 查看某一天的餐单与评分.
   *
   * @param userId 当前用户 id.
   * @param date 日期，须在本周内.
   * @return 饮食记录视图.
   * @throws BusinessException 日期不在本周（4001）、未建档（3001）或没有执行中的方案（6003）时.
   */
  public DietDayVo getDay(Long userId, LocalDate date) {
    LocalDate today = checkInCurrentWeek(date);
    PlannedWeek planned = weekMenuQueryService.loadPlannedWeek(userId);
    return toDayVo(
        userId, planned, date, today, dietDayRepository.findByUserIdAndDate(userId, date));
  }

  /**
   * 整体保存某一天的餐单.
   *
   * @param userId 当前用户 id.
   * @param date 日期，须在本周内.
   * @param cmd 各餐食材.
   * @return 保存后的饮食记录视图.
   * @throws BusinessException 日期不在本周（4001）、食材不存在（4002）或克重超出范围（4003）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public DietDayVo saveDay(Long userId, LocalDate date, SaveDietDayCmd cmd) {
    LocalDate today = checkInCurrentWeek(date);
    List<Meal> meals = toMeals(userId, cmd);
    return edit(userId, date, today, (day, targets) -> day.update(meals));
  }

  /**
   * 用餐食灵感替换对应餐次的食材.
   *
   * @param userId 当前用户 id.
   * @param date 日期，须在本周内.
   * @param inspirationCode 灵感编码.
   * @return 保存后的饮食记录视图.
   * @throws BusinessException 日期不在本周（4001）或灵感不存在（4005）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public DietDayVo applyInspiration(Long userId, LocalDate date, String inspirationCode) {
    LocalDate today = checkInCurrentWeek(date);
    MealInspiration inspiration =
        mealInspirationRepository.findAll().stream()
            .filter(candidate -> candidate.code().equals(inspirationCode))
            .findFirst()
            .orElseThrow(() -> new BusinessException(NutritionErrorCode.INSPIRATION_NOT_FOUND));
    Meal meal = inspiration.toMeal(foodsByCode(userId, codesOf(inspiration.portions())));
    return edit(userId, date, today, (day, targets) -> day.replaceMeal(meal));
  }

  /**
   * 按把关提醒一键追加食材：低于代谢底线时按缺口补加餐，其余提醒追加固定份量，见 {@link DietFixCalculator}.
   *
   * @param userId 当前用户 id.
   * @param date 日期，须在本周内.
   * @param alertCode 提醒种类.
   * @return 保存后的饮食记录视图.
   * @throws BusinessException 日期不在本周（4001），或该提醒没有可追加的食材、当天已不低于安全下限（4004）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public DietDayVo applyFix(Long userId, LocalDate date, DietAlertCode alertCode) {
    LocalDate today = checkInCurrentWeek(date);
    alertCode.checkAddFoods();
    Map<String, Food> foods = foodsByCode(userId, codesOf(alertCode.getFixItems()));
    List<MealItem> portions =
        alertCode.getFixItems().stream()
            .map(portion -> MealItem.of(requireFood(foods, portion.foodCode()), portion.grams()))
            .toList();
    return edit(
        userId,
        date,
        today,
        (day, targets) ->
            day.addItems(
                alertCode.getFixSlot(),
                dietFixCalculator.fixItems(alertCode, portions, day.getMeals(), targets)));
  }

  /**
   * 把某一天当前生效的餐单（调整过的或方案推荐的）复制到本周另一天.
   *
   * @param userId 当前用户 id.
   * @param date 来源日期，须在本周内.
   * @param cmd 目标日期.
   * @return 目标日期保存后的饮食记录视图.
   * @throws BusinessException 来源或目标日期不在本周（4001）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public DietDayVo copyDay(Long userId, LocalDate date, CopyDietDayCmd cmd) {
    LocalDate today = checkInCurrentWeek(date);
    checkInCurrentWeek(cmd.getTargetDate());
    List<Meal> sourceMeals =
        dietDayRepository
            .findByUserIdAndDate(userId, date)
            .map(DietDay::getMeals)
            .orElseGet(() -> plannedMeals(weekMenuQueryService.loadPlannedWeek(userId), date));
    log.info("复制饮食记录, userId={}, from={}, to={}", userId, date, cmd.getTargetDate());
    return edit(userId, cmd.getTargetDate(), today, (day, targets) -> day.update(sourceMeals));
  }

  /**
   * 恢复某一天为方案推荐餐单：删除这一天的饮食记录.
   *
   * @param userId 当前用户 id.
   * @param date 日期，须在本周内.
   * @return 恢复后的饮食记录视图.
   * @throws BusinessException 日期不在本周（4001）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public DietDayVo resetDay(Long userId, LocalDate date) {
    LocalDate today = checkInCurrentWeek(date);
    dietDayRepository.deleteByUserIdAndDate(userId, date);
    log.info("恢复方案推荐餐单, userId={}, date={}", userId, date);
    PlannedWeek planned = weekMenuQueryService.loadPlannedWeek(userId);
    return toDayVo(userId, planned, date, today, Optional.empty());
  }

  /**
   * 修改某一天的餐单并保存：没有记录时先以方案推荐餐单建档.
   *
   * @param userId 用户 id.
   * @param date 日期.
   * @param today 今天.
   * @param change 对饮食记录的修改，可以参考这一天的目标.
   * @return 保存后的饮食记录视图.
   */
  private DietDayVo edit(
      Long userId, LocalDate date, LocalDate today, BiConsumer<DietDay, DietTargets> change) {
    PlannedWeek planned = weekMenuQueryService.loadPlannedWeek(userId);
    Optional<DailyCheckIn> checkIn = dailyCheckInRepository.findByUserIdAndDate(userId, date);
    DietDay day =
        dietDayRepository
            .findByUserIdAndDate(userId, date)
            .orElseGet(() -> DietDay.create(userId, date, plannedMeals(planned, date)));
    change.accept(day, dietTargetsOf(planned, targetsOn(planned, date, checkIn)));
    DietDay saved = dietDayRepository.save(day);
    log.info(
        "保存饮食记录, userId={}, date={}, items={}",
        userId,
        date,
        saved.getMeals().stream().mapToInt(meal -> meal.items().size()).sum());
    return dietAssembler.toDayVo(state(planned, date, today, checkIn, Optional.of(saved)));
  }

  /**
   * 组装某一天的饮食记录视图.
   *
   * @param userId 用户 id.
   * @param planned 方案推荐餐单及其依据.
   * @param date 日期.
   * @param today 今天.
   * @param saved 这一天的饮食记录；没有调整过时为空.
   * @return 饮食记录视图.
   */
  private DietDayVo toDayVo(
      Long userId, PlannedWeek planned, LocalDate date, LocalDate today, Optional<DietDay> saved) {
    Optional<DailyCheckIn> checkIn = dailyCheckInRepository.findByUserIdAndDate(userId, date);
    return dietAssembler.toDayVo(state(planned, date, today, checkIn, saved));
  }

  /**
   * 计算某一天的目标、生效餐单与评分.
   *
   * @param planned 方案推荐餐单及其依据.
   * @param date 日期.
   * @param today 今天.
   * @param checkIn 这一天的打卡；没有打卡时按计划（状态正常、训练未完成）计算.
   * @param saved 这一天的饮食记录；没有调整过时沿用方案推荐餐单.
   * @return 计算结果.
   */
  private DietDayState state(
      PlannedWeek planned,
      LocalDate date,
      LocalDate today,
      Optional<DailyCheckIn> checkIn,
      Optional<DietDay> saved) {
    DayTargets targets = targetsOn(planned, date, checkIn);
    List<Meal> meals = saved.map(DietDay::getMeals).orElseGet(() -> plannedMeals(planned, date));
    return new DietDayState(
        date,
        date.equals(today),
        saved.isPresent(),
        targets,
        meals,
        dietEvaluator.evaluate(meals, dietTargetsOf(planned, targets)));
  }

  /**
   * 计算某一天的目标：按当天打卡的身体状态与训练完成情况，没有打卡按计划.
   *
   * @param planned 方案推荐餐单及其依据.
   * @param date 日期.
   * @param checkIn 这一天的打卡.
   * @return 当天目标.
   */
  private DayTargets targetsOn(
      PlannedWeek planned, LocalDate date, Optional<DailyCheckIn> checkIn) {
    DayCondition condition =
        checkIn
            .map(DailyCheckIn::toCondition)
            .orElseGet(() -> DayCondition.planned(date.getDayOfWeek()));
    return dayTargetCalculator.calculate(planned.body(), planned.settings(), condition);
  }

  /**
   * 取饮食评分所需的目标，安全下限来自身体档案.
   *
   * @param planned 方案推荐餐单及其依据.
   * @param targets 当天目标.
   * @return 饮食评分目标.
   */
  private static DietTargets dietTargetsOf(PlannedWeek planned, DayTargets targets) {
    return new DietTargets(
        targets.targetKcal(),
        planned.body().metrics().safeMinKcal(),
        targets.proteinG(),
        targets.fatG(),
        targets.fiberG(),
        targets.dietTag());
  }

  /**
   * 取方案推荐的某一天的四餐.
   *
   * @param planned 方案推荐餐单.
   * @param date 日期.
   * @return 四餐.
   */
  private static List<Meal> plannedMeals(PlannedWeek planned, LocalDate date) {
    return planned.menu().day(date.getDayOfWeek()).meals();
  }

  /**
   * 校验日期在本周内.
   *
   * @param date 日期.
   * @return 今天（业务时区）.
   */
  private LocalDate checkInCurrentWeek(LocalDate date) {
    LocalDate today = LocalDate.now(clock);
    DietWeek.containing(today).checkContains(date);
    return today;
  }

  /**
   * 入参解析为各餐：食材批量查询一次，克重由领域层校验.
   *
   * @param userId 当前用户 id；别人的自定义食材视为不存在.
   * @param cmd 保存餐单的入参.
   * @return 各餐.
   */
  private List<Meal> toMeals(Long userId, SaveDietDayCmd cmd) {
    Map<String, Food> foods =
        foodsByCode(
            userId,
            cmd.getMeals().stream()
                .flatMap(meal -> meal.getItems().stream())
                .map(DietItemCmd::getFoodCode)
                .collect(Collectors.toSet()));
    return cmd.getMeals().stream()
        .map(meal ->
            new Meal(
                meal.getSlot(),
                meal.getItems().stream()
                    .map(item ->
                        MealItem.of(requireFood(foods, item.getFoodCode()), item.getGrams()))
                    .toList()))
        .toList();
  }

  /**
   * 按编码批量查询用户能用的食材：系统食材与本人的自定义食材（含已下架的，已记录的餐单仍要能保存），别人的自定义食材不返回.
   *
   * @param userId 当前用户 id.
   * @param codes 食材编码.
   * @return 食材，按编码索引.
   */
  private Map<String, Food> foodsByCode(Long userId, Collection<String> codes) {
    return foodRepository.findByCodes(codes).stream()
        .filter(food -> food.isVisibleTo(userId))
        .collect(Collectors.toMap(Food::getCode, Function.identity()));
  }

  /**
   * 取出食材，不存在时提示刷新.
   *
   * @param foods 食材，按编码索引.
   * @param code 食材编码.
   * @return 食材.
   * @throws BusinessException 食材不存在时，错误码为 FOOD_NOT_FOUND.
   */
  private static Food requireFood(Map<String, Food> foods, String code) {
    Food food = foods.get(code);
    if (food == null) {
      throw new BusinessException(NutritionErrorCode.FOOD_NOT_FOUND, "食材不存在或已下架，请刷新后重试");
    }
    return food;
  }

  /**
   * 取出一组份量引用的食材编码.
   *
   * @param portions 份量引用.
   * @return 食材编码.
   */
  private static List<String> codesOf(List<FoodPortion> portions) {
    return portions.stream().map(FoodPortion::foodCode).distinct().toList();
  }
}
