package com.fitcraft.domain.report;

import com.fitcraft.domain.body.BmiLevel;
import com.fitcraft.domain.plan.PlanGoal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * 阶段身体报告（原型 {@code generateBodyReport}）：统计本周一到今天的饮食、蛋白、训练、睡眠饮水，结合本周期体重趋势给出五维得分、综合评分与建议.
 *
 * <p>与原型的差异：原型固定按整周 7 天统计，这里只统计已经过去的日子，今天的训练完成了才计入应练；睡眠与饮水取本周记录过的日子的平均值，没有记录的部分按 70%
 * 计；本周还没有应练的训练时训练履约记满分；建议里不提步数（没有步数来源），并按增肌目标单独给出体重建议；不输出“击败 x% 用户”.
 *
 * @author wbh.
 * @since 2026/12/17 17:39:04.
 */
public final class BodyReportCalculator {

  /** 没有数据时的默认得分. */
  private static final int DEFAULT_SCORE = 70;

  /** 满分. */
  private static final int FULL_SCORE = 100;

  /** 蛋白吃够目标时的得分，超出目标后最多到满分. */
  private static final BigDecimal PROTEIN_ON_TARGET = new BigDecimal("95");

  /** 训练全部完成时的履约分（另加 10 分基础分）. */
  private static final BigDecimal WORKOUT_COMPLETION = new BigDecimal("90");

  /** 训练履约的基础分. */
  private static final int WORKOUT_BASE = 10;

  /** 睡眠充足的小时数. */
  private static final BigDecimal ENOUGH_SLEEP_HOURS = new BigDecimal("7");

  /** 睡眠部分的满分. */
  private static final BigDecimal SLEEP_FULL = new BigDecimal("55");

  /** 睡眠不足时每小时的得分. */
  private static final BigDecimal SLEEP_PER_HOUR = new BigDecimal("7.5");

  /** 饮水部分的满分. */
  private static final BigDecimal WATER_FULL = new BigDecimal("45");

  /** 没有记录时按满分的多少计. */
  private static final BigDecimal MISSING_RATIO = new BigDecimal("0.7");

  /** 蛋白达标率不低于该值时认为保肌良好. */
  private static final int GOOD_PROTEIN = 82;

  /** 蛋白达标率不低于该值时评价为保肌优秀. */
  private static final int MUSCLE_PRESERVED = 80;

  /** 中间计算保留的小数位数. */
  private static final int SCALE = 6;

  /** 睡眠展示保留的小数位数. */
  private static final int SLEEP_SCALE = 1;

  /**
   * 生成身体报告.
   *
   * @param input 本周执行情况与本周期体重记录.
   * @return 身体报告.
   */
  public BodyReport generate(BodyReportInput input) {
    Objects.requireNonNull(input, "input");
    List<DayProgress> scored = input.days().stream().filter(day -> day.dietScore() > 0).toList();
    int diet = average(scored.stream().map(DayProgress::dietScore));
    int protein = average(scored.stream().map(BodyReportCalculator::proteinPercent));
    WorkoutTally workout = WorkoutTally.of(input);
    BigDecimal avgSleep = averageSleep(input.days());
    Integer avgWater = averageWater(input.days());
    int recovery = recoveryScore(avgSleep, avgWater, input.targetWaterMl());
    WeightTrend trend = WeightTrend.of(input.weights(), input.goal());
    List<DimensionScore> scores =
        List.of(
            new DimensionScore(ReportDimension.DIET, diet),
            new DimensionScore(ReportDimension.PROTEIN, protein),
            new DimensionScore(ReportDimension.WORKOUT, workout.score()),
            new DimensionScore(ReportDimension.RECOVERY, recovery),
            new DimensionScore(ReportDimension.TREND, trend.score()));
    List<String> prescriptions = new ArrayList<>();
    prescriptions.add(trendAdvice(input.goal(), input.bmiLevel(), trend));
    prescriptions.add(proteinAdvice(protein));
    prescriptions.add(sleepAdvice(avgSleep, workout));
    return new BodyReport(
        overall(scores),
        scores,
        trend.weightChangeKg(),
        trend.bodyFatChangePct(),
        trend.plateau(),
        workout.done(),
        workout.due(),
        avgSleep,
        avgWater,
        protein >= MUSCLE_PRESERVED ? "保肌优秀" : "建议补蛋白",
        prescriptions);
  }

  /**
   * 单日蛋白达标分：吃够目标得 95，超出按比例加，最多 100.
   *
   * @param day 单日执行情况.
   * @return 达标分.
   */
  private static int proteinPercent(DayProgress day) {
    BigDecimal target = BigDecimal.valueOf(Math.max(1, day.targetProteinG()));
    int percent =
        day.proteinG()
            .multiply(PROTEIN_ON_TARGET)
            .divide(target, 0, RoundingMode.HALF_UP)
            .intValue();
    return Math.min(FULL_SCORE, percent);
  }

  /**
   * 本周记录过睡眠的日子的平均睡眠.
   *
   * @param days 本周执行情况.
   * @return 平均睡眠，保留 1 位小数；没有记录时为 null.
   */
  private static BigDecimal averageSleep(List<DayProgress> days) {
    List<BigDecimal> hours =
        days.stream().map(DayProgress::sleepHours).filter(Objects::nonNull).toList();
    if (hours.isEmpty()) {
      return null;
    }
    BigDecimal sum = hours.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    return sum.divide(BigDecimal.valueOf(hours.size()), SLEEP_SCALE, RoundingMode.HALF_UP);
  }

  /**
   * 本周记录过饮水的日子的平均饮水.
   *
   * @param days 本周执行情况.
   * @return 平均饮水，单位 ml；没有记录时为 null.
   */
  private static Integer averageWater(List<DayProgress> days) {
    List<Integer> water = days.stream().map(DayProgress::waterMl).filter(ml -> ml > 0).toList();
    return water.isEmpty() ? null : average(water.stream());
  }

  /**
   * 睡眠饮水分：睡够 7 小时得 55（不足按每小时 7.5），饮水达标得 45（按比例），没有记录的部分按 70% 计.
   *
   * @param avgSleep 平均睡眠，可空.
   * @param avgWater 平均饮水，可空.
   * @param targetWaterMl 饮水目标.
   * @return 睡眠饮水分.
   */
  private static int recoveryScore(BigDecimal avgSleep, Integer avgWater, int targetWaterMl) {
    BigDecimal sleep = SLEEP_FULL.multiply(MISSING_RATIO);
    if (avgSleep != null) {
      sleep =
          avgSleep.compareTo(ENOUGH_SLEEP_HOURS) >= 0
              ? SLEEP_FULL
              : avgSleep.multiply(SLEEP_PER_HOUR);
    }
    BigDecimal water = WATER_FULL.multiply(MISSING_RATIO);
    if (avgWater != null) {
      BigDecimal ratio =
          BigDecimal.valueOf(avgWater)
              .multiply(WATER_FULL)
              .divide(BigDecimal.valueOf(Math.max(1, targetWaterMl)), SCALE, RoundingMode.HALF_UP);
      water = ratio.min(WATER_FULL);
    }
    return Math.min(FULL_SCORE, sleep.add(water).setScale(0, RoundingMode.HALF_UP).intValue());
  }

  /**
   * 综合评分：各维度得分按权重加权后四舍五入.
   *
   * @param scores 五维得分.
   * @return 综合评分.
   */
  private static int overall(List<DimensionScore> scores) {
    return scores.stream()
        .map(score -> score.dimension().getWeight().multiply(BigDecimal.valueOf(score.score())))
        .reduce(BigDecimal.ZERO, BigDecimal::add)
        .setScale(0, RoundingMode.HALF_UP)
        .intValue();
  }

  /**
   * 整数平均值，四舍五入；没有值时为默认分 70.
   *
   * @param values 值.
   * @return 平均值.
   */
  private static int average(Stream<Integer> values) {
    List<Integer> list = values.toList();
    if (list.isEmpty()) {
      return DEFAULT_SCORE;
    }
    long sum = list.stream().mapToLong(Integer::longValue).sum();
    return BigDecimal.valueOf(sum)
        .divide(BigDecimal.valueOf(list.size()), 0, RoundingMode.HALF_UP)
        .intValue();
  }

  /**
   * 体重趋势建议：维持期单独关注执行与恢复，其余按体重状况和目标给出建议.
   *
   * @param goal 方案目标.
   * @param bmiLevel BMI 分级.
   * @param trend 体重趋势.
   * @return 建议.
   */
  private static String trendAdvice(PlanGoal goal, BmiLevel bmiLevel, WeightTrend trend) {
    BigDecimal change = trend.weightChangeKg() == null ? BigDecimal.ZERO : trend.weightChangeKg();
    if (goal == PlanGoal.MAINTAIN) {
      return "维持期先看三餐是否规律、训练后能否恢复。若体重持续变化或感到疲劳，请找医生或营养师复核。";
    }
    if (bmiLevel == BmiLevel.UNDERWEIGHT) {
      return "当前偏瘦，建议先请医生或营养师评估体重变化和能量需要，再决定如何安排力量训练。";
    }
    if (trend.plateau()) {
      return "近期体重进入短暂平台期：切勿继续压低热量，本周建议安排 1 天平热量高碳「回碳日」，并将日均步数提升 1500 步。";
    }
    if (goal == PlanGoal.MUSCLE_GAIN) {
      return change.signum() > 0
          ? "增肌期体重上升 " + change.toPlainString() + " kg，保持训练日干净盈余与渐进超负荷，留意腰围避免脂肪增长过快。"
          : "增肌期体重"
              + (change.signum() < 0 ? "下降 " + change.abs().toPlainString() + " kg" : "持平")
              + "，先对照方案核对实际进食、力量表现和恢复情况。若体重持续下降，请咨询医生或营养师。";
    }
    if (change.compareTo(WeightTrend.STEADY_LOSS_KG) < 0) {
      String bodyFat =
          trend.bodyFatChangePct() == null ? "" : "，体脂变化 " + signed(trend.bodyFatChangePct()) + "%";
      return "本周期体重稳降 " + change.abs().toPlainString() + " kg" + bodyFat + "，维持当前练吃节奏即可。";
    }
    return "体重波动平缓，建议核对烹饪油与外卖酱料，确保完成本周计划训练。";
  }

  /**
   * 蛋白建议.
   *
   * @param protein 蛋白达标率.
   * @return 建议.
   */
  private static String proteinAdvice(int protein) {
    return protein >= GOOD_PROTEIN
        ? "本周平均蛋白达标率 " + protein + "%，保肌效果良好，有助于稳定基础代谢。"
        : "本周蛋白达标率 " + protein + "% 偏低，每餐建议补足 1 掌心优质蛋白（虾/鱼/瘦牛肉/蛋）。";
  }

  /**
   * 睡眠建议.
   *
   * @param avgSleep 平均睡眠，可空.
   * @param workout 本周训练统计.
   * @return 建议.
   */
  private static String sleepAdvice(BigDecimal avgSleep, WorkoutTally workout) {
    if (avgSleep == null) {
      return "本周还没有记录睡眠，可以在「今日」页记录；睡眠不足 7 小时易升高皮质醇与甜食渴望。";
    }
    String hours = avgSleep.toPlainString();
    if (avgSleep.compareTo(ENOUGH_SLEEP_HOURS) < 0) {
      return "近期睡眠 " + hours + "h 偏短，易升高皮质醇与甜食渴望，建议提前 30 分钟入睡。";
    }
    String training =
        workout.due() == 0 ? "" : " 与本周训练完成 " + workout.done() + "/" + workout.due() + " 次";
    return "睡眠 " + hours + "h" + training + "，恢复节律稳定。";
  }

  /**
   * 带正负号的变化量，正数前加“+”.
   *
   * @param value 变化量.
   * @return 文本.
   */
  private static String signed(BigDecimal value) {
    return value.signum() > 0 ? "+" + value.toPlainString() : value.toPlainString();
  }

  /**
   * 本周到今天为止的训练统计.
   *
   * @param done 已完成次数.
   * @param due 应完成次数.
   * @author wbh.
   * @since 2026/12/17 17:39:04.
   */
  private record WorkoutTally(int done, int due) {

    /**
     * 统计训练：过去的训练日都算应练，今天的训练完成了才算.
     *
     * @param input 报告输入.
     * @return 训练统计.
     */
    static WorkoutTally of(BodyReportInput input) {
      int done = 0;
      int due = 0;
      for (DayProgress day : input.days()) {
        if (day.trainingDay() && day.workoutDone()) {
          done++;
          due++;
        } else if (day.trainingDay() && day.date().isBefore(input.today())) {
          due++;
        }
      }
      return new WorkoutTally(done, due);
    }

    /**
     * 训练履约分：round(完成 / 应练 × 90) + 10，最多 100；还没有应练的训练时记满分.
     *
     * @return 履约分.
     */
    int score() {
      if (due == 0) {
        return FULL_SCORE;
      }
      int completion =
          WORKOUT_COMPLETION
              .multiply(BigDecimal.valueOf(done))
              .divide(BigDecimal.valueOf(due), 0, RoundingMode.HALF_UP)
              .intValue();
      return Math.min(FULL_SCORE, completion + WORKOUT_BASE);
    }
  }
}
