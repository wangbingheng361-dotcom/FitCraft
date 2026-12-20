package com.fitcraft.domain.plan;

import static com.fitcraft.domain.training.WorkoutType.FULL_BODY;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.body.FitnessCondition;
import com.fitcraft.domain.body.MetabolismCalculator;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Year;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 方案库按档案给出建议，安全把关优先于目标与活动水平.
 *
 * @author Codex.
 * @since 2026/12/20 00:58:00.
 */
class TemplateAssessmentTest {

  /** 对齐原型人设的年份. */
  private static final Year YEAR = Year.of(2026);

  /** 方案库与启用共用的检查器. */
  private final PlanSafetyChecker checker = new PlanSafetyChecker();

  /** 林晚每周轻度活动，短课减脂与目标一致，优先于四练方案. */
  @Test
  void assess_lightActivityAndLowerTarget_prefersShortCut() {
    BodySnapshot body = PlanFixtures.linWan();

    TemplateAssessment result = assess(PlanFixtures.shortCut(), body);

    assertThat(result.recommendation()).contains("轻度", "减重");
    assertThat(result.blockers()).isEmpty();
    assertThat(assess(PlanFixtures.balancedCut(), body).recommendation()).isNull();
  }

  /** 陈浩膝盖不适，优先从低冲击维持方案开始，并提示线下评估. */
  @Test
  void assess_kneeInjury_prioritizesRecovery() {
    BodySnapshot body = PlanFixtures.chenHao();

    TemplateAssessment result = assess(PlanFixtures.starter(), body);

    assertThat(result.recommendation()).contains("低冲击");
    assertThat(result.cautions()).anyMatch(note -> note.contains("就医"));
    assertThat(assess(PlanFixtures.shortCut(), body).recommendation()).isNull();
  }

  /** 有腰椎敏感时，不因活动水平或减重意愿而优先推荐加量. */
  @Test
  void assess_lumbarSensitivity_prefersStarter() {
    TemplateAssessment result = assess(PlanFixtures.starter(), PlanFixtures.linWanWithLumbar());

    assertThat(result.recommendation()).contains("低冲击");
    assertThat(result.cautions()).anyMatch(note -> note.contains("腰椎"));
  }

  /** 无伤病的久坐用户也从两练起步，先把运动排进日程. */
  @Test
  void assess_sedentary_prefersStarter() {
    BodySnapshot body = withActivity(ActivityLevel.SEDENTARY);

    assertThat(assess(PlanFixtures.starter(), body).recommendation()).contains("久坐");
    assertThat(assess(PlanFixtures.shortCut(), body).recommendation()).isNull();
  }

  /** 中度活动的林晚已有运动习惯，可考虑每周四练. */
  @Test
  void assess_moderateActivity_prefersFourDays() {
    BodySnapshot body = withActivity(ActivityLevel.MODERATE);

    assertThat(assess(PlanFixtures.balancedCut(), body).recommendation()).contains("4 练");
    assertThat(assess(PlanFixtures.shortCut(), body).recommendation()).isNull();
  }

  /** 方案库也保留原有安全检查给出的全部拦截原因. */
  @Test
  void assess_restDayBelowMinimum_noRecommendation() {
    TemplateAssessment result = assess(PlanFixtures.kneeSafe(), PlanFixtures.linWan());

    assertThat(result.blockers()).singleElement().asString().contains("1334", "1341");
    assertThat(result.recommendation()).isNull();
  }

  /** 苏禾偏瘦，塑形也有缺口，不能绕过减脂限制，增肌需先评估. */
  @Test
  void assess_underweight_blocksDeficitAndAvoidsAutomaticBulking() {
    BodySnapshot body = PlanFixtures.suHe();

    assertThat(assess(PlanFixtures.homeTone(), body).blockers()).anyMatch(s -> s.contains("偏瘦"));
    assertThat(assess(PlanFixtures.leanBulk(), body).recommendation()).isNull();
    assertThat(assess(PlanFixtures.leanBulk(), body).cautions()).anyMatch(s -> s.contains("偏瘦"));
  }

  /** 体重目标等于当前体重，维持方案优先，热量缺口方案需提示方向不符. */
  @Test
  void assess_atTarget_prefersMaintenance() {
    BodySnapshot body = PlanFixtures.linWan();
    BodyProfile profile = body.profile();
    profile.update(
        profile.getPersonalInfo(),
        profile.getMeasurement(),
        body.weightKg(),
        profile.getCondition());

    assertThat(assess(PlanFixtures.starter(), body).recommendation()).contains("目标体重");
    assertThat(assess(PlanFixtures.shortCut(), body).cautions()).anyMatch(s -> s.contains("目标不同"));
  }

  /** 规律运动、希望增重的标准体重用户看到增肌建议，并保留经验门槛. */
  @Test
  void assess_higherTarget_highlightsStrengthExperience() {
    BodySnapshot body = withActivity(ActivityLevel.ACTIVE);
    BodyProfile profile = body.profile();
    profile.update(
        profile.getPersonalInfo(),
        profile.getMeasurement(),
        body.weightKg().add(BigDecimal.ONE),
        profile.getCondition());

    TemplateAssessment result = assess(PlanFixtures.splitGain(), body);

    assertThat(result.recommendation()).contains("增重");
    assertThat(result.cautions()).anyMatch(s -> s.contains("力量训练经验"));
  }

  /** 塑形休息日低于摄入下限时，预览和启用均应拦截. */
  @Test
  void assess_recompBelowFloor_blocks() {
    BodySnapshot body = withActivity(ActivityLevel.SEDENTARY);
    BodyProfile profile = body.profile();
    profile.recordMeasurement(new BodyMeasurement(new BigDecimal("55"), null, null, null));
    BodySnapshot lighter =
        new BodySnapshot(profile, new MetabolismCalculator().calculate(profile, YEAR));

    TemplateAssessment result = assess(PlanFixtures.homeStrength(), lighter);

    assertThat(result.blockers()).anyMatch(s -> s.contains("热量下限"));
  }

  /** 目标体重对应偏瘦时，先复核目标，避免推荐缺口. */
  @Test
  void assess_underweightTarget_blocksCut() {
    BodySnapshot body = PlanFixtures.linWan();
    BodyProfile profile = body.profile();
    profile.update(
        profile.getPersonalInfo(),
        profile.getMeasurement(),
        PlanFixtures.suHe().weightKg(),
        profile.getCondition());

    TemplateAssessment result = assess(PlanFixtures.shortCut(), body);

    assertThat(result.blockers()).anyMatch(s -> s.contains("目标体重"));
    assertThat(result.recommendation()).isNull();
  }

  /** 按出生年份推算尚未成年的用户不使用成人模板. */
  @Test
  void assess_minor_blocksAdultTemplates() {
    TemplateAssessment result =
        checker.assessTemplate(
            template(PlanFixtures.starter()), PlanFixtures.linWan(), Year.of(2016));

    assertThat(result.blockers()).anyMatch(s -> s.contains("成人"));
    assertThat(result.recommendation()).isNull();
  }

  /** 两练起步课不制造热量缺口，休息日也保持林晚的 1844 kcal 基线. */
  @Test
  void calculate_starter_keepsEnergyOnBothDays() {
    DayTargetCalculator calculator = new DayTargetCalculator();

    List<DayTargets> week = calculator.plannedWeek(PlanFixtures.linWan(), PlanFixtures.starter());

    assertThat(week).hasSize(WeeklySchedule.DAYS_PER_WEEK);
    assertThat(week).extracting(DayTargets::targetKcal).containsOnly(1844);
    assertThat(week.getFirst().proteinG()).isEqualTo(101);
    assertThat(week.getLast().dayOfWeek()).isEqualTo(DayOfWeek.SUNDAY);
  }

  /** 短课方案按实际课时展示，休息不计入；练、休预算与餐单使用同一口径. */
  @Test
  void calculate_shortCut_matchesScheduleAndMenu() {
    PlanSettings settings = PlanFixtures.shortCut();

    List<DayTargets> week = new DayTargetCalculator().plannedWeek(PlanFixtures.linWan(), settings);

    assertThat(settings.schedule().durationLabel()).isEqualTo("20–25 分钟");
    assertThat(week.getFirst().targetKcal()).isEqualTo(1644);
    assertThat(week.getLast().targetKcal()).isEqualTo(1584);
    assertThat(week.getFirst().recommendedWorkout()).isEqualTo(FULL_BODY);
  }

  /**
   * 用林晚的数据模拟不同的运动习惯.
   *
   * @param activity 活动水平.
   * @return 更新后的身体状况.
   */
  private static BodySnapshot withActivity(ActivityLevel activity) {
    BodyProfile profile = PlanFixtures.linWan().profile();
    profile.update(
        profile.getPersonalInfo(),
        profile.getMeasurement(),
        profile.getTargetWeightKg(),
        new FitnessCondition(activity, Set.of()));
    return new BodySnapshot(profile, new MetabolismCalculator().calculate(profile, YEAR));
  }

  /**
   * 评估本年度方案.
   *
   * @param settings 模板参数.
   * @param body 身体状况.
   * @return 评估意见.
   */
  private TemplateAssessment assess(PlanSettings settings, BodySnapshot body) {
    return checker.assessTemplate(template(settings), body, YEAR);
  }

  /**
   * 按新版课程的训练强度构造测试模板.
   *
   * @param settings 模板参数.
   * @return 内置方案.
   */
  private static PlanTemplate template(PlanSettings settings) {
    Intensity intensity =
        switch (settings.goal()) {
          case MUSCLE_GAIN -> Intensity.HIGH;
          case MAINTAIN -> Intensity.LOW;
          case RECOMP -> Intensity.MEDIUM;
          case FAT_LOSS ->
              settings.sessionMinutes() == FULL_BODY.getDurationMinutes()
                  ? Intensity.LOW
                  : Intensity.MEDIUM;
        };
    return PlanTemplate.builder().settings(settings).intensity(intensity).build();
  }
}
