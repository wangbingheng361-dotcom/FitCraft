package com.fitcraft.domain.report;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitcraft.domain.body.BmiLevel;
import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.WeightRecord;
import com.fitcraft.domain.plan.PlanGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 阶段身体报告测试：三个示例人设与原型 {@code generateBodyReport} 的结果核对，并覆盖周中、无记录、平台期与增肌掉秤.
 *
 * <p>原型按整周 7 天统计；这里只统计本周到今天为止的日子，测试取今天为周日（整周都已过去），数值与原型一致。原型的睡眠与饮水取单日值，
 * 这里取本周记录过的日子的平均值，测试每天填同一个值；原型建议里的“日均步数”没有数据来源，已去掉.
 *
 * @author wbh.
 * @since 2026/12/17 17:34:06.
 */
class BodyReportCalculatorTest {

  /** 本周一. */
  private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

  /** 今天：本周日，整周都已过去. */
  private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 6);

  /** 三个人设的方案都是周一、二、四、五训练，周三、六、日休息或拉伸. */
  private static final boolean[] TRAINING = {true, true, false, true, true, false, false};

  /** 三个人设本周完成了周一、二、四、五的训练（原型 completedWorkoutDays [0,1,3,4]）. */
  private static final boolean[] DONE = {true, true, false, true, true, false, false};

  /** 被测领域服务. */
  private final BodyReportCalculator calculator = new BodyReportCalculator();

  /** 林晚温和减脂：综合 96，五维 99 / 100 / 100 / 83 / 92，体重稳降 2.6kg、体脂 -1.5%，与原型一致. */
  @Test
  void generate_linWan_matchesPrototype() {
    BodyReport report =
        calculator.generate(
            new BodyReportInput(
                PlanGoal.FAT_LOSS,
                BmiLevel.NORMAL,
                2020,
                SUNDAY,
                week(
                    "99,98,100,99,98,96,100",
                    "139.6,129.4,131.2,139.6,129.4,103.9,131.2",
                    101,
                    1250,
                    "7.2"),
                weights(
                    "11-22|63.8|29.1 11-24|63.5|28.9 11-26|63.1|28.7 11-28|63.3|28.6"
                        + " 11-30|62.6|28.3 12-01|62.2|28.1 12-02|62.0|27.9"
                        + " 12-03|61.6|27.8 12-04|61.5|27.7 12-05|61.2|27.6")));

    assertThat(report.overallScore()).isEqualTo(96);
    assertThat(scores(report)).containsExactly(99, 100, 100, 83, 92);
    assertThat(report.weightChangeKg()).isEqualByComparingTo("-2.6");
    assertThat(report.bodyFatChangePct()).isEqualByComparingTo("-1.5");
    assertThat(report.plateau()).isFalse();
    assertThat(report.workoutDone()).isEqualTo(4);
    assertThat(report.workoutDue()).isEqualTo(4);
    assertThat(report.musclePreservationLabel()).isEqualTo("保肌优秀");
    assertThat(report.prescriptions())
        .containsExactly(
            "本周期体重稳降 2.6 kg，体脂变化 -1.5%，维持当前练吃节奏即可。",
            "本周平均蛋白达标率 100%，保肌效果良好，有助于稳定基础代谢。", "睡眠 7.2h 与本周训练完成 4/4 次，恢复节律稳定。");
  }

  /** 陈浩大基数护膝：综合 93，五维 93 / 100 / 100 / 77 / 92，睡眠 6.8h 提示偏短，与原型一致. */
  @Test
  void generate_chenHao_matchesPrototype() {
    BodyReport report =
        calculator.generate(
            new BodyReportInput(
                PlanGoal.FAT_LOSS,
                BmiLevel.OBESE,
                3020,
                SUNDAY,
                week(
                    "94,96,84,100,96,96,84",
                    "171.1,165.3,169.5,171.1,165.3,142.5,169.5",
                    133,
                    1750,
                    "6.8"),
                weights(
                    "11-22|96.2|30.2 11-24|95.6|30.0 11-26|94.9|29.7 11-28|94.4|29.5"
                        + " 11-30|93.7|29.2 12-01|93.1|29.0 12-02|92.8|28.8"
                        + " 12-03|92.2|28.6 12-04|91.9|28.5 12-05|91.5|28.4")));

    assertThat(report.overallScore()).isEqualTo(93);
    assertThat(scores(report)).containsExactly(93, 100, 100, 77, 92);
    assertThat(report.weightChangeKg()).isEqualByComparingTo("-4.7");
    assertThat(report.bodyFatChangePct()).isEqualByComparingTo("-1.8");
    assertThat(report.prescriptions()).first().isEqualTo("本周期体重稳降 4.7 kg，体脂变化 -1.8%，维持当前练吃节奏即可。");
    assertThat(report.prescriptions()).last().isEqualTo("近期睡眠 6.8h 偏短，易升高皮质醇与甜食渴望，建议提前 30 分钟入睡。");
  }

  /** 苏禾偏瘦增肌时保留原型评分，建议先接受评估，不指定统一的热量盈余和训练频率. */
  @Test
  void generate_suHe_preservesScoreAndAdvisesAssessment() {
    BodyReport report =
        calculator.generate(
            new BodyReportInput(
                PlanGoal.MUSCLE_GAIN,
                BmiLevel.UNDERWEIGHT,
                1634,
                SUNDAY,
                week(
                    "92,92,90,92,92,90,90",
                    "172.8,172.8,163.9,172.8,172.8,163.9,163.9",
                    89,
                    1500,
                    "7.8"),
                weights(
                    "11-22|48.2|20.8 11-25|48.5|20.7 11-28|48.7|20.7"
                        + " 12-01|49.0|20.6 12-03|49.3|20.5 12-05|49.5|20.5")));

    assertThat(report.overallScore()).isEqualTo(95);
    assertThat(scores(report)).containsExactly(91, 100, 100, 96, 88);
    assertThat(report.weightChangeKg()).isEqualByComparingTo("1.3");
    assertThat(report.bodyFatChangePct()).isEqualByComparingTo("-0.3");
    assertThat(report.prescriptions()).first().isEqualTo("当前偏瘦，建议先请医生或营养师评估体重变化和能量需要，再决定如何安排力量训练。");
  }

  /** 维持期不鼓励追求降重，即使体重下降也只提示复盘习惯和恢复. */
  @Test
  void generate_maintenance_focusesOnConsistency() {
    BodyReport report = calculator.generate(input(PlanGoal.MAINTAIN, SUNDAY, linWanWeek()));

    assertThat(report.plateau()).isFalse();
    assertThat(report.prescriptions()).first().asString().contains("维持", "恢复");
    assertThat(report.scoreOf(ReportDimension.TREND)).isLessThan(92);
  }

  /** 周三查看：周一完成、周二漏练计入应练，今天还没练不算漏练，训练履约 round(1/2×90)+10 = 55. */
  @Test
  void generate_wednesdayTodayNotDone_countsOnlyPastMisses() {
    List<DayProgress> days = week("99,98,100", "139.6,129.4,131.2", 101, 1250, "7.2");
    days.set(1, withWorkout(days.get(1), false));
    days.set(2, withTraining(days.get(2)));

    BodyReport report = calculator.generate(input(PlanGoal.FAT_LOSS, MONDAY.plusDays(2), days));

    assertThat(report.workoutDone()).isEqualTo(1);
    assertThat(report.workoutDue()).isEqualTo(2);
    assertThat(report.scoreOf(ReportDimension.WORKOUT)).isEqualTo(55);
  }

  /** 本周还没到应练日时训练履约记满分. */
  @Test
  void generate_noTrainingDueYet_workoutFullScore() {
    List<DayProgress> days = week("99", "139.6", 101, 1250, "7.2");
    days.set(0, withWorkout(days.get(0), false));

    BodyReport report = calculator.generate(input(PlanGoal.FAT_LOSS, MONDAY, days));

    assertThat(report.workoutDue()).isZero();
    assertThat(report.scoreOf(ReportDimension.WORKOUT)).isEqualTo(100);
  }

  /** 没有记录睡眠与饮水时睡眠饮水按 70 计，建议提醒去记录睡眠. */
  @Test
  void generate_noSleepOrWater_recoveryDefaultsTo70() {
    List<DayProgress> days =
        week("99,98,100,99,98,96,100", "139.6,129.4,131.2,139.6,129.4,103.9,131.2", 101, 0, null);

    BodyReport report = calculator.generate(input(PlanGoal.FAT_LOSS, SUNDAY, days));

    assertThat(report.scoreOf(ReportDimension.RECOVERY)).isEqualTo(70);
    assertThat(report.avgSleepHours()).isNull();
    assertThat(report.avgWaterMl()).isNull();
    assertThat(report.prescriptions())
        .last()
        .isEqualTo("本周还没有记录睡眠，可以在「今日」页记录；睡眠不足 7 小时易升高皮质醇与甜食渴望。");
  }

  /** 饮食评分全为 0（没有可评分的日子）时饮食与蛋白按 70 计；只有一次体重记录时变化为 0，减脂按“持平”给 78. */
  @Test
  void generate_noScoredDaysSingleWeight_defaults() {
    List<DayProgress> days = week("0,0", "0,0", 101, 1250, "7.2");

    BodyReport report =
        calculator.generate(
            new BodyReportInput(
                PlanGoal.FAT_LOSS,
                BmiLevel.NORMAL,
                2020,
                MONDAY.plusDays(1),
                days,
                weights("11-30|62.6|")));

    assertThat(scores(report)).startsWith(70, 70);
    assertThat(report.weightChangeKg()).isEqualByComparingTo("0");
    assertThat(report.bodyFatChangePct()).isNull();
    assertThat(report.scoreOf(ReportDimension.TREND)).isEqualTo(78);
    assertThat(report.prescriptions()).first().isEqualTo("体重波动平缓，建议核对烹饪油与外卖酱料，确保完成本周计划训练。");
  }

  /** 减脂期最近 4 次体重波动不超过 0.25kg 时判定平台期，建议安排回碳日. */
  @Test
  void generate_fatLossFlatLastFourWeights_detectsPlateau() {
    List<WeightRecord> flat =
        weights("11-22|63.8| 11-28|62.4| 12-01|62.3| 12-03|62.5| 12-05|62.3|");

    BodyReport report =
        calculator.generate(
            new BodyReportInput(
                PlanGoal.FAT_LOSS, BmiLevel.NORMAL, 2020, SUNDAY, linWanWeek(), flat));

    assertThat(report.plateau()).isTrue();
    assertThat(report.prescriptions())
        .first()
        .isEqualTo("近期体重进入短暂平台期：切勿继续压低热量，本周建议安排 1 天平热量高碳「回碳日」，并将日均步数提升 1500 步。");
  }

  /** 平台期只针对减脂目标：紧致塑形同样的体重曲线不判定平台期. */
  @Test
  void generate_recompFlatWeights_noPlateau() {
    List<WeightRecord> flat =
        weights("11-22|63.8| 11-28|62.4| 12-01|62.3| 12-03|62.5| 12-05|62.3|");

    BodyReport report =
        calculator.generate(
            new BodyReportInput(
                PlanGoal.RECOMP, BmiLevel.NORMAL, 2020, SUNDAY, linWanWeek(), flat));

    assertThat(report.plateau()).isFalse();
  }

  /** 增肌方案已有热量预算，体重下降时先复核执行情况，避免在预算上重复增加固定热量. */
  @Test
  void generate_muscleGainWeightDrop_reviewsIntakeBeforeAdjusting() {
    BodyReport report =
        calculator.generate(
            new BodyReportInput(
                PlanGoal.MUSCLE_GAIN,
                BmiLevel.NORMAL,
                2020,
                SUNDAY,
                linWanWeek(),
                weights("11-22|60.0| 12-05|59.2|")));

    assertThat(report.scoreOf(ReportDimension.TREND)).isEqualTo(65);
    assertThat(report.prescriptions())
        .first()
        .isEqualTo("增肌期体重下降 0.8 kg，先对照方案核对实际进食、力量表现和恢复情况。若体重持续下降，请咨询医生或营养师。");
  }

  /**
   * 林晚本周的执行情况，用于只关心体重的用例.
   *
   * @return 一周 7 天.
   */
  private static List<DayProgress> linWanWeek() {
    return week(
        "99,98,100,99,98,96,100", "139.6,129.4,131.2,139.6,129.4,103.9,131.2", 101, 1250, "7.2");
  }

  /**
   * 林晚的身体条件加上给定目标、今天与执行情况，体重取建档时与本周各一次.
   *
   * @param goal 方案目标.
   * @param today 今天.
   * @param days 本周到今天为止的执行情况.
   * @return 报告输入.
   */
  private static BodyReportInput input(PlanGoal goal, LocalDate today, List<DayProgress> days) {
    return new BodyReportInput(
        goal, BmiLevel.NORMAL, 2020, today, days, weights("11-22|63.8|29.1 11-30|62.6|28.3"));
  }

  /**
   * 从周一起按天构造执行情况；训练日与完成情况取 {@link #TRAINING}、{@link #DONE}.
   *
   * @param scores 每天的饮食评分，逗号分隔；个数即天数.
   * @param proteins 每天吃到的蛋白质克数，逗号分隔.
   * @param targetProtein 每天的蛋白目标克数.
   * @param waterMl 每天的饮水量.
   * @param sleepHours 每天的睡眠小时；null 表示没有记录.
   * @return 可修改的执行情况列表.
   */
  private static List<DayProgress> week(
      String scores, String proteins, int targetProtein, int waterMl, String sleepHours) {
    String[] scoreParts = scores.split(",");
    String[] proteinParts = proteins.split(",");
    List<DayProgress> days = new ArrayList<>();
    for (int i = 0; i < scoreParts.length; i++) {
      days.add(
          new DayProgress(
              MONDAY.plusDays(i),
              Integer.parseInt(scoreParts[i]),
              new BigDecimal(proteinParts[i]),
              targetProtein,
              TRAINING[i],
              DONE[i],
              waterMl,
              sleepHours == null ? null : new BigDecimal(sleepHours)));
    }
    return days;
  }

  /**
   * 改变某天的训练完成情况.
   *
   * @param day 原执行情况.
   * @param done 是否完成训练.
   * @return 新的执行情况.
   */
  private static DayProgress withWorkout(DayProgress day, boolean done) {
    return new DayProgress(
        day.date(),
        day.dietScore(),
        day.proteinG(),
        day.targetProteinG(),
        day.trainingDay(),
        done,
        day.waterMl(),
        day.sleepHours());
  }

  /**
   * 把某天改成还没完成的训练日.
   *
   * @param day 原执行情况.
   * @return 新的执行情况.
   */
  private static DayProgress withTraining(DayProgress day) {
    return new DayProgress(
        day.date(),
        day.dietScore(),
        day.proteinG(),
        day.targetProteinG(),
        true,
        false,
        day.waterMl(),
        day.sleepHours());
  }

  /**
   * 解析体重记录：空格分隔的“月-日|体重|体脂率”，体脂率可空，年份为 2026.
   *
   * @param history 体重记录.
   * @return 按日期升序的体重记录.
   */
  private static List<WeightRecord> weights(String history) {
    return Arrays.stream(history.split(" "))
        .map(entry -> entry.split("\\|", -1))
        .map(parts ->
            WeightRecord.builder()
                .userId(1L)
                .date(LocalDate.parse("2026-" + parts[0]))
                .measurement(
                    new BodyMeasurement(
                        new BigDecimal(parts[1]),
                        parts[2].isEmpty() ? null : new BigDecimal(parts[2]),
                        null,
                        null))
                .build())
        .toList();
  }

  /**
   * 按维度顺序取出五项得分.
   *
   * @param report 报告.
   * @return 饮食、蛋白、训练、睡眠饮水、体态趋势的得分.
   */
  private static List<Integer> scores(BodyReport report) {
    return report.scores().stream().map(DimensionScore::score).toList();
  }
}
