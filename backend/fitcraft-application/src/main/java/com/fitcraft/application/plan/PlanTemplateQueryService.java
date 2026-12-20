package com.fitcraft.application.plan;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.plan.DayTargetCalculator;
import com.fitcraft.domain.plan.DayTargets;
import com.fitcraft.domain.plan.PlanSafetyChecker;
import com.fitcraft.domain.plan.PlanTemplate;
import com.fitcraft.domain.plan.PlanTemplateRepository;
import com.fitcraft.domain.plan.TemplateAssessment;
import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 方案库查询用例；内置方案只有个位数，列表直接附带详情与分周阶段.
 *
 * @author wbh.
 * @since 2026/12/16 23:18:10.
 */
@Service
@RequiredArgsConstructor
public class PlanTemplateQueryService {

  /** 内置方案仓储. */
  private final PlanTemplateRepository planTemplateRepository;

  /** 方案对象转换. */
  private final PlanAssembler planAssembler;

  /** 一次加载身体数据，供整批模板复用. */
  private final BodyProfileAppService bodyProfileAppService;

  /** 与启用流程共用的初筛. */
  private final PlanSafetyChecker checker;

  /** 与排餐共用的每日目标计算. */
  private final DayTargetCalculator calculator;

  /** 推算用户年龄的业务时钟. */
  private final Clock clock;

  /**
   * 查询上架中的内置方案，未建档时仅展示课程和饮食说明.
   *
   * @param userId 当前用户 id.
   * @return 方案视图列表.
   */
  public List<PlanTemplateVo> listTemplates(Long userId) {
    Optional<BodySnapshot> body = bodyProfileAppService.findSnapshot(userId);
    Year year = Year.now(clock);
    return planTemplateRepository.findEnabled().stream()
        .map(template ->
            body.map(snapshot -> preview(template, snapshot, year))
                .orElseGet(() -> planAssembler.toTemplateVo(template, null, List.of())))
        .toList();
  }

  /**
   * 只对允许启用的模板计算并返回个人营养预算.
   *
   * @param template 内置方案.
   * @param body 身体状况.
   * @param year 业务年份.
   * @return 方案预览.
   */
  private PlanTemplateVo preview(PlanTemplate template, BodySnapshot body, Year year) {
    TemplateAssessment assessment = checker.assessTemplate(template, body, year);
    List<DayTargets> days =
        assessment.blockers().isEmpty()
            ? calculator.plannedWeek(body, template.getSettings())
            : List.of();
    return planAssembler.toTemplateVo(template, assessment, days);
  }
}
