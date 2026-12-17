package com.fitcraft.domain.nutrition;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * 大餐对冲测试：数值与原型 {@code engine.js#calcCheatMealRescue} 一致.
 *
 * @author wbh.
 * @since 2026/12/17 02:48:00.
 */
class CheatMealRescueTest {

  /**
   * 超出热量限制在 150~2000 kcal，微调与快走时长各自封顶.
   *
   * @param input 估算的超出热量.
   * @param excess 计入的超出热量.
   * @param fatGrams 折合脂肪.
   * @param trim 每天微调热量.
   * @param walk 每天快走分钟.
   */
  @ParameterizedTest
  @CsvSource({"500,500,65,138,25", "1200,1200,156,220,45", "100,150,19,41,15", "333,333,43,92,17"})
  void forExcess_variousExcess_matchesPrototype(
      int input, int excess, int fatGrams, int trim, int walk) {
    assertThat(CheatMealRescue.forExcess(input))
        .isEqualTo(new CheatMealRescue(excess, fatGrams, trim, walk));
  }

  /** 说明与步骤带上计算出的数值，并强调绝不绝食. */
  @Test
  void steps_500Kcal_describeGentleTrimAndWalk() {
    CheatMealRescue rescue = CheatMealRescue.forExcess(500);

    assertThat(rescue.reassurance())
        .isEqualTo("超出 500 kcal 理论仅折合 65g 脂肪。明早秤上若上涨 1kg，80% 为高钠与糖原储水，2~3 天自然回落。");
    assertThat(rescue.steps())
        .containsExactly(
            "未来 2 天每天温和微调 -138 kcal（约少半碗主食），绝不绝食",
            "明后两天餐后各快走 25 分钟",
            "明日饮水 +500ml，晚餐选菠菜/芦笋/黄瓜高钾排水肿");
  }
}
