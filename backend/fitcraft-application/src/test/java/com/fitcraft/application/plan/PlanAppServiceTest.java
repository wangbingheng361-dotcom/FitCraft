package com.fitcraft.application.plan;

import static com.fitcraft.application.plan.PlanTestFixtures.CLOCK;
import static com.fitcraft.application.plan.PlanTestFixtures.TODAY;
import static com.fitcraft.application.plan.PlanTestFixtures.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.plan.CheckStatus;
import com.fitcraft.domain.plan.PlanErrorCode;
import com.fitcraft.domain.plan.PlanSafetyChecker;
import com.fitcraft.domain.plan.PlanSelection;
import com.fitcraft.domain.plan.PlanStatus;
import com.fitcraft.domain.plan.PlanTemplateRepository;
import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.fitcraft.domain.shared.BusinessException;
import java.time.DayOfWeek;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link PlanAppService} 方案把关、启用与结束测试.
 *
 * @author wbh.
 * @since 2026/12/16 23:38:30.
 */
@ExtendWith(MockitoExtension.class)
class PlanAppServiceTest {

  /** 身体档案用例. */
  @Mock private BodyProfileAppService bodyProfileAppService;

  /** 内置方案仓储. */
  @Mock private PlanTemplateRepository planTemplateRepository;

  /** 用户方案仓储. */
  @Mock private UserPlanRepository userPlanRepository;

  /** 被测服务. */
  private PlanAppService service;

  /** 组装被测服务：真实把关检查器与 MapStruct 生成的转换器，时钟固定在周一. */
  @BeforeEach
  void setUp() {
    service =
        new PlanAppService(
            bodyProfileAppService,
            planTemplateRepository,
            userPlanRepository,
            new PlanSafetyChecker(),
            new PlanAssemblerImpl(),
            CLOCK);
  }

  /** 林晚启用温和减脂方案：首次启用新建用户方案，从今天的第 1 周开始. */
  @Test
  void activateTemplate_gentleCutForLinWan_startsPlanToday() {
    givenLinWan();
    when(planTemplateRepository.findEnabledByCode("plan_gentle_cut"))
        .thenReturn(Optional.of(PlanTestFixtures.gentleCut()));
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
    when(userPlanRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    ActivePlanVo vo = service.activateTemplate(USER_ID, templateCmd("plan_gentle_cut"));

    assertThat(vo.templateCode()).isEqualTo("plan_gentle_cut");
    assertThat(vo.startDate()).isEqualTo(TODAY);
    assertThat(vo.currentWeek()).isEqualTo(1);
    assertThat(vo.settings().trainingDays()).isEqualTo(4);
    assertThat(vo.phases()).hasSize(2);
  }

  /** 林晚启用护膝方案：休息日热量跌破安全底线，拒绝启用且提示语列出拦截结论. */
  @Test
  void activateTemplate_kneeSafeForLinWan_throwsPlanBlocked() {
    givenLinWan();
    when(planTemplateRepository.findEnabledByCode("plan_knee_safe"))
        .thenReturn(Optional.of(PlanTestFixtures.kneeSafe()));

    assertThatThrownBy(() -> service.activateTemplate(USER_ID, templateCmd("plan_knee_safe")))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> {
              assertThat(e.getErrorCode()).isEqualTo(PlanErrorCode.PLAN_BLOCKED);
              assertThat(e.getMessage()).contains("休息日热量 (1334 kcal) 低于安全底线 (1341 kcal)");
            });
    verify(userPlanRepository, never()).save(any());
  }

  /** 方案编码不存在或已下架时返回方案不存在. */
  @Test
  void activateTemplate_unknownCode_throwsTemplateNotFound() {
    when(planTemplateRepository.findEnabledByCode("plan_missing")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.activateTemplate(USER_ID, templateCmd("plan_missing")))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(PlanErrorCode.TEMPLATE_NOT_FOUND));
  }

  /** 已结束过内置方案的用户启用自定义方案：复用原记录，清空来源编码并重新开始. */
  @Test
  void activateCustom_previouslyEndedPlan_restartsAsCustom() {
    givenLinWan();
    UserPlan previous =
        UserPlan.start(
            USER_ID, PlanSelection.of(PlanTestFixtures.gentleCut()), TODAY.minusDays(40));
    previous.end(TODAY.minusDays(10));
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.of(previous));
    when(userPlanRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    ActivePlanVo vo = service.activateCustom(USER_ID, PlanTestFixtures.safeCustomCmd());

    UserPlan saved = captureSaved();
    assertThat(saved).isSameAs(previous);
    assertThat(saved.getStatus()).isEqualTo(PlanStatus.ACTIVE);
    assertThat(saved.getEndDate()).isNull();
    assertThat(vo.custom()).isTrue();
    assertThat(vo.templateCode()).isNull();
    assertThat(vo.startDate()).isEqualTo(TODAY);
    assertThat(vo.phases()).hasSize(UserPlan.CUSTOM_PLAN_PHASES.size());
  }

  /** 自定义方案把关只返回结果，不保存. */
  @Test
  void checkCustomPlan_safeSettings_returnsSafeWithoutSaving() {
    givenLinWan();

    PlanCheckVo vo = service.checkCustomPlan(USER_ID, PlanTestFixtures.safeCustomCmd());

    assertThat(vo.status()).isEqualTo(CheckStatus.SAFE);
    assertThat(vo.statusLabel()).isEqualTo("安全把关通过");
    assertThat(vo.trainingDays()).isEqualTo(4);
    verify(userPlanRepository, never()).save(any());
  }

  /** 查看方案：开始 9 天后处于第 2 周，并按业务时区给出今天是周几. */
  @Test
  void getActivePlan_startedNineDaysAgo_returnsSecondWeek() {
    UserPlan plan =
        UserPlan.start(USER_ID, PlanSelection.of(PlanTestFixtures.gentleCut()), TODAY.minusDays(9));
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.of(plan));
    when(planTemplateRepository.findByCode("plan_gentle_cut"))
        .thenReturn(Optional.of(PlanTestFixtures.gentleCut()));

    ActivePlanVo vo = service.getActivePlan(USER_ID);

    assertThat(vo.currentWeek()).isEqualTo(2);
    assertThat(vo.completed()).isFalse();
    assertThat(vo.todayDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
  }

  /** 方案已结束时不能再结束，返回没有执行中的方案. */
  @Test
  void endPlan_alreadyEnded_throwsNoActivePlan() {
    UserPlan plan =
        UserPlan.start(USER_ID, PlanSelection.of(PlanTestFixtures.gentleCut()), TODAY.minusDays(9));
    plan.end(TODAY.minusDays(1));
    when(userPlanRepository.findByUserId(USER_ID)).thenReturn(Optional.of(plan));

    assertThatThrownBy(() -> service.endPlan(USER_ID))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(PlanErrorCode.NO_ACTIVE_PLAN));
    verify(userPlanRepository, never()).save(any());
  }

  /** 让身体档案用例返回林晚的身体状况. */
  private void givenLinWan() {
    when(bodyProfileAppService.loadSnapshot(USER_ID)).thenReturn(PlanTestFixtures.linWan());
  }

  /**
   * 构造启用内置方案的入参.
   *
   * @param code 方案编码.
   * @return 入参.
   */
  private static ActivateTemplatePlanCmd templateCmd(String code) {
    return ActivateTemplatePlanCmd.builder().templateCode(code).build();
  }

  /**
   * 取得最后一次保存的用户方案.
   *
   * @return 保存的用户方案.
   */
  private UserPlan captureSaved() {
    ArgumentCaptor<UserPlan> captor = ArgumentCaptor.forClass(UserPlan.class);
    verify(userPlanRepository).save(captor.capture());
    return captor.getValue();
  }
}
