package com.fitcraft.domain.plan;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.BmiLevel;
import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.body.MetabolismCalculator;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

/**
 * 成人方案库的初筛结论。只依据已知档案和课表提示选择方向，不推断训练经验或诊断伤病.
 *
 * @param recommendation 建议优先了解该方案的理由，没有则为空.
 * @param blockers 不允许启用的原因.
 * @param cautions 启用前需要留意的条件.
 * @author Codex.
 * @since 2026/12/20 01:00:19.
 */
public record TemplateAssessment(
    String recommendation, List<String> blockers, List<String> cautions) {

  /** 成人模板适用的起始年龄，按当前年份与出生年份差近似. */
  private static final int ADULT_AGE = 18;

  /** 轻度活动用户优先考虑的每周训练天数上限，与档案的轻度活动选项一致. */
  private static final int LIGHT_TRAINING_DAYS = 3;

  /** 对评估结果做不可变拷贝. */
  public TemplateAssessment {
    blockers = List.copyOf(blockers);
    cautions = List.copyOf(cautions);
  }

  /**
   * 先应用通用安全检查，再核对成人模板的适用范围和用户目标.
   *
   * @param template 上架的模板.
   * @param body 当前档案和代谢指标.
   * @param year 当前业务年份.
   * @param check 方案参数的安全检查结果.
   * @return 方案库初筛结果.
   */
  static TemplateAssessment evaluate(
      PlanTemplate template, BodySnapshot body, Year year, PlanCheckResult check) {
    if (body.profile().getPersonalInfo().ageAt(year) < ADULT_AGE) {
      return new TemplateAssessment(
          null, List.of("内置方案按成人设计。未满 18 岁请在监护人陪同下咨询儿科医生或营养师。"), List.of());
    }
    List<String> blockers = new ArrayList<>(check.blockingTitles());
    PlanGoal goal = template.getSettings().goal();
    if (goal == PlanGoal.RECOMP) {
      if (body.metrics().bmiLevel() == BmiLevel.UNDERWEIGHT) {
        blockers.add("当前偏瘦，塑形方案仍有热量缺口，请先咨询医生或营养师。");
      }
      if (check.restDayKcal() < body.metrics().safeMinKcal()) {
        blockers.add("塑形方案的休息日摄入低于你的热量下限，可先选择维持体重。");
      }
    }
    if ((goal.isFatLoss() || goal == PlanGoal.RECOMP)
        && MetabolismCalculator.targetBmiLevel(body.profile()) == BmiLevel.UNDERWEIGHT) {
      blockers.add("目标体重对应的 BMI 偏瘦，请先在身体档案中复核目标。");
    }
    String recommendation =
        blockers.isEmpty() && check.status() == CheckStatus.SAFE ? recommend(template, body) : null;
    return new TemplateAssessment(recommendation, blockers, cautions(template, body, check));
  }

  /**
   * 只建议与现有活动习惯和目标相符的起点，偏瘦时不自行建议加练或增重.
   *
   * @param template 通过安全检查的模板.
   * @param body 当前档案和代谢指标.
   * @return 建议理由，未匹配时为 null.
   */
  private static String recommend(PlanTemplate template, BodySnapshot body) {
    PlanGoal goal = template.getSettings().goal();
    ActivityLevel activity = body.profile().getCondition().activityLevel();
    boolean starter = goal == PlanGoal.MAINTAIN && template.getIntensity() == Intensity.LOW;
    if (body.metrics().bmiLevel() == BmiLevel.UNDERWEIGHT) {
      return null;
    }
    if (body.avoidsHighImpact()) {
      return starter ? "先评估身体状况，再从低冲击训练起步，留意练习时和次日的感受。" : null;
    }
    if (activity == ActivityLevel.SEDENTARY) {
      return starter ? "你平时久坐，先固定两天练力量，等恢复稳定再增加训练量。" : null;
    }
    int direction = body.profile().getTargetWeightKg().compareTo(body.weightKg());
    if (direction == 0) {
      return starter ? "你已在目标体重，先维持日常饮食，用力量训练巩固习惯。" : null;
    }
    return direction > 0 ? forGain(goal, activity, body) : forLoss(template, activity);
  }

  /**
   * 增重意愿和活动习惯只用作了解增肌计划的入口.
   *
   * @param goal 模板目标.
   * @param activity 日常活动水平.
   * @param body 当前身体状况.
   * @return 增肌建议，未匹配时为 null.
   */
  private static String forGain(PlanGoal goal, ActivityLevel activity, BodySnapshot body) {
    return goal == PlanGoal.MUSCLE_GAIN
            && activity != ActivityLevel.LIGHT
            && body.metrics().bmiLevel() == BmiLevel.NORMAL
        ? "你希望增重且平时运动规律。已有抗阻训练经验时，可考虑分化训练。"
        : null;
  }

  /**
   * 轻度活动和规律运动用户按一周训练频率选择减脂课.
   *
   * @param template 内置方案.
   * @param activity 日常活动水平.
   * @return 减脂建议，未匹配时为 null.
   */
  private static String forLoss(PlanTemplate template, ActivityLevel activity) {
    if (!template.getSettings().goal().isFatLoss() || template.getIntensity() == Intensity.HIGH) {
      return null;
    }
    int days = template.getSettings().schedule().trainingDayCount();
    if (activity == ActivityLevel.LIGHT) {
      return days <= LIGHT_TRAINING_DAYS ? "按你目前的轻度活动量，减重可从短课起步。" : null;
    }
    return days > LIGHT_TRAINING_DAYS ? "你有规律运动习惯，可尝试每周 " + days + " 练，力量和有氧分开安排。" : null;
  }

  /**
   * 补充参数校验无法判断的风险和目标冲突。伤病动作的具体替换由训练课提供.
   *
   * @param template 内置方案.
   * @param body 当前档案和代谢指标.
   * @param check 通用安全检查结果.
   * @return 启用前注意事项.
   */
  private static List<String> cautions(
      PlanTemplate template, BodySnapshot body, PlanCheckResult check) {
    List<String> notes = new ArrayList<>();
    check.issues().stream()
        .filter(issue -> issue.level() == IssueLevel.AMBER)
        .map(PlanIssue::title)
        .forEach(notes::add);
    if (!body.injuries().isEmpty()) {
      String areas =
          String.join("、", body.injuries().stream().sorted().map(i -> i.getLabel()).toList());
      notes.add("档案记录了" + areas + "。系统不能判断伤情，请先就医或由康复师评估，疼痛时立即停止。");
    }
    if (body.metrics().bmiLevel() == BmiLevel.UNDERWEIGHT) {
      notes.add("当前偏瘦，建议先请医生或营养师评估体重变化和能量需要。");
    }
    if (template.getIntensity() == Intensity.HIGH) {
      notes.add("需要已有力量训练经验，并能在下次训练前充分恢复。");
    }
    PlanGoal goal = template.getSettings().goal();
    int direction = body.profile().getTargetWeightKg().compareTo(body.weightKg());
    if (goal == PlanGoal.MUSCLE_GAIN && direction <= 0) {
      notes.add("这套方案增加能量摄入，与你当前的体重目标不同。");
    } else if ((goal.isFatLoss() || goal == PlanGoal.RECOMP) && direction >= 0) {
      notes.add("这套方案设有热量缺口，与你当前的体重目标不同。");
    }
    return notes;
  }
}
