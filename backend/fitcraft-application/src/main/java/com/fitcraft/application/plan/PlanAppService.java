package com.fitcraft.application.plan;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.plan.PlanErrorCode;
import com.fitcraft.domain.plan.PlanPhase;
import com.fitcraft.domain.plan.PlanSafetyChecker;
import com.fitcraft.domain.plan.PlanSelection;
import com.fitcraft.domain.plan.PlanTemplate;
import com.fitcraft.domain.plan.PlanTemplateRepository;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.shared.BusinessException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 减脂方案用例：自定义方案把关、启用内置或自定义方案、结束方案，以及查看执行中的方案.
 *
 * <p>内置方案与自定义方案启用前都经过同一套安全把关，存在红色拦截项时拒绝启用.
 *
 * @author wbh.
 * @since 2026/12/16 23:22:50.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlanAppService {

  /** 拒绝启用时拼接多条拦截结论的分隔符. */
  private static final String TITLE_SEPARATOR = "；";

  /** 身体档案用例，提供身体状况. */
  private final BodyProfileAppService bodyProfileAppService;

  /** 内置方案仓储. */
  private final PlanTemplateRepository planTemplateRepository;

  /** 用户方案仓储. */
  private final UserPlanRepository userPlanRepository;

  /** 安全把关领域服务. */
  private final PlanSafetyChecker planSafetyChecker;

  /** 方案对象转换. */
  private final PlanAssembler planAssembler;

  /** 系统时钟，用于取得今天的日期. */
  private final Clock clock;

  /**
   * 对自定义方案做安全把关，不保存.
   *
   * @param userId 当前用户 id.
   * @param cmd 自定义方案参数.
   * @return 把关结果.
   * @throws BusinessException 未建档（3001）或参数超出合理范围（6004）时.
   */
  public PlanCheckVo checkCustomPlan(Long userId, CustomPlanCmd cmd) {
    BodySnapshot body = bodyProfileAppService.loadSnapshot(userId);
    return planAssembler.toVo(planSafetyChecker.check(planAssembler.toSettings(cmd), body));
  }

  /**
   * 启用内置方案；已有方案时切换为新方案并从今天重新开始.
   *
   * @param userId 当前用户 id.
   * @param cmd 启用入参.
   * @return 执行中的方案.
   * @throws BusinessException 方案不存在（6001）、未建档（3001）或存在红色拦截项（6002）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public ActivePlanVo activateTemplate(Long userId, ActivateTemplatePlanCmd cmd) {
    PlanTemplate template =
        planTemplateRepository
            .findEnabledByCode(cmd.getTemplateCode())
            .orElseThrow(() -> new BusinessException(PlanErrorCode.TEMPLATE_NOT_FOUND));
    BodySnapshot body = bodyProfileAppService.loadSnapshot(userId);
    List<String> blockers =
        planSafetyChecker.assessTemplate(template, body, Year.now(clock)).blockers();
    return activate(userId, PlanSelection.of(template), template.getPhases(), blockers);
  }

  /**
   * 启用自定义方案；已有方案时切换为新方案并从今天重新开始.
   *
   * @param userId 当前用户 id.
   * @param cmd 自定义方案参数.
   * @return 执行中的方案.
   * @throws BusinessException 参数超出合理范围（6004）、未建档（3001）或存在红色拦截项（6002）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public ActivePlanVo activateCustom(Long userId, CustomPlanCmd cmd) {
    PlanSelection selection = PlanSelection.custom(planAssembler.toSettings(cmd));
    BodySnapshot body = bodyProfileAppService.loadSnapshot(userId);
    List<String> blockers = planSafetyChecker.check(selection.settings(), body).blockingTitles();
    return activate(userId, selection, UserPlan.CUSTOM_PLAN_PHASES, blockers);
  }

  /**
   * 结束执行中的方案.
   *
   * @param userId 当前用户 id.
   * @throws BusinessException 没有执行中的方案时，错误码为 NO_ACTIVE_PLAN.
   */
  @Transactional(rollbackFor = Exception.class)
  public void endPlan(Long userId) {
    UserPlan plan = loadActivePlan(userId);
    plan.end(LocalDate.now(clock));
    userPlanRepository.save(plan);
    log.info("结束方案, userId={}, templateCode={}", userId, plan.getTemplateCode());
  }

  /**
   * 查看执行中的方案.
   *
   * @param userId 当前用户 id.
   * @return 执行中的方案.
   * @throws BusinessException 没有执行中的方案时，错误码为 NO_ACTIVE_PLAN.
   */
  public ActivePlanVo getActivePlan(Long userId) {
    UserPlan plan = loadActivePlan(userId);
    return toActiveVo(plan, phasesOf(plan), LocalDate.now(clock));
  }

  /**
   * 把关通过后保存用户方案.
   *
   * @param userId 当前用户 id.
   * @param selection 选定的方案.
   * @param phases 分周阶段.
   * @param blockers 按最新档案和待保存方案得出的拦截结论.
   * @return 执行中的方案.
   * @throws BusinessException 存在红色拦截项时，错误码为 PLAN_BLOCKED，提示语列出各项拦截结论.
   */
  private ActivePlanVo activate(
      Long userId, PlanSelection selection, List<PlanPhase> phases, List<String> blockers) {
    if (!blockers.isEmpty()) {
      throw new BusinessException(
          PlanErrorCode.PLAN_BLOCKED,
          PlanErrorCode.PLAN_BLOCKED.getDefaultMessage()
              + "："
              + String.join(TITLE_SEPARATOR, blockers));
    }
    LocalDate today = LocalDate.now(clock);
    Optional<UserPlan> existing = userPlanRepository.findByUserId(userId);
    UserPlan plan = existing.orElseGet(() -> UserPlan.start(userId, selection, today));
    existing.ifPresent(found -> found.restart(selection, today));
    UserPlan saved = userPlanRepository.save(plan);
    log.info(
        "启用方案, userId={}, templateCode={}, switched={}",
        userId,
        selection.templateCode(),
        existing.isPresent());
    return toActiveVo(saved, phases, today);
  }

  /**
   * 加载执行中的方案，不存在或已结束时抛出业务异常.
   *
   * @param userId 用户 id.
   * @return 执行中的方案.
   */
  private UserPlan loadActivePlan(Long userId) {
    return userPlanRepository
        .findByUserId(userId)
        .filter(UserPlan::isActive)
        .orElseThrow(() -> new BusinessException(PlanErrorCode.NO_ACTIVE_PLAN));
  }

  /**
   * 取得用户方案的分周阶段：自定义方案用默认阶段，内置方案取来源方案的阶段.
   *
   * @param plan 用户方案.
   * @return 分周阶段.
   */
  private List<PlanPhase> phasesOf(UserPlan plan) {
    if (plan.isCustom()) {
      return UserPlan.CUSTOM_PLAN_PHASES;
    }
    return planTemplateRepository
        .findByCode(plan.getTemplateCode())
        .map(PlanTemplate::getPhases)
        .orElse(List.of());
  }

  /**
   * 组装执行中方案视图.
   *
   * @param plan 用户方案.
   * @param phases 分周阶段.
   * @param today 今天的日期.
   * @return 执行中方案视图.
   */
  private ActivePlanVo toActiveVo(UserPlan plan, List<PlanPhase> phases, LocalDate today) {
    return planAssembler.toActiveVo(plan, phases, today);
  }
}
