package com.fitcraft.domain.nutrition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.ErrorCode;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * 份量单位测试：按份数换算克重、按克重折回最接近的半份并生成描述，以及单位本身的取值校验.
 *
 * <p>示例数据取自系统食材库：白米饭 1拳约 150g、苹果 1个约 180g、白灼虾仁约 12只 160g、牛油果半个 60g、橄榄油 1瓷勺约 10g.
 *
 * @author wbh.
 * @since 2026/12/18 00:51:41.
 */
class PortionUnitTest {

  /** 白米饭：1拳约 150g. */
  private static final PortionUnit FIST = unit("拳", "150");

  /** 苹果：1个约 180g. */
  private static final PortionUnit APPLE = unit("个", "180");

  /** 白灼虾仁：12只约 160g，每只 13.33g. */
  private static final PortionUnit SHRIMP = unit("只", "13.33");

  /** 牛油果：1个约 120g，推荐半个. */
  private static final PortionUnit AVOCADO = unit("个", "120");

  /** 橄榄油：1瓷勺约 10g. */
  private static final PortionUnit SPOON = unit("瓷勺", "10");

  /** 一拳半米饭按 150g/拳折算为 225g. */
  @Test
  void gramsFor_oneAndHalfFists_multipliesUnitGrams() {
    assertThat(FIST.gramsFor(new BigDecimal("1.5"))).isEqualTo(225);
  }

  /** 12只虾仁为 159.96g，四舍五入到整克为 160g，与推荐单份一致. */
  @Test
  void gramsFor_fractionalUnitGrams_roundsHalfUp() {
    assertThat(SHRIMP.gramsFor(BigDecimal.valueOf(12))).isEqualTo(160);
  }

  /** 份数须按半份调整，且换算后的克重落在单份 10~1000g 内：米饭最多 6.5拳（975g）. */
  @Test
  void gramsFor_outOfRangeOrNotHalfStep_throws() {
    String message = "按拳计须在 0.5~6.5拳 之间，按半拳调整，当前为 ";
    assertOutOfMeal(() -> FIST.gramsFor(BigDecimal.valueOf(7)), message + "7拳");
    assertOutOfMeal(() -> FIST.gramsFor(new BigDecimal("1.3")), message + "1.3拳");
    assertOutOfMeal(() -> FIST.gramsFor(BigDecimal.ZERO), message + "0拳");
  }

  /** 230g 米饭约 1.53拳，折回最接近的半份为 1.5拳. */
  @Test
  void unitsFor_grams_roundsToNearestHalf() {
    assertThat(FIST.unitsFor(230)).isEqualByComparingTo("1.5");
    assertThat(FIST.unitsFor(30)).isEqualByComparingTo("0");
  }

  /** 克重正好是整份或半份时直接写份数：360g 苹果为 2个，60g 牛油果为半个，160g 虾仁为 12只. */
  @Test
  void describe_exactUnits_writesCount() {
    assertThat(APPLE.describe(360)).isEqualTo("2个");
    assertThat(AVOCADO.describe(60)).isEqualTo("半个");
    assertThat(SHRIMP.describe(160)).isEqualTo("12只");
  }

  /** 克重落在半份之间时写“约”：230g 米饭约 1.5拳，70g 牛油果约半个. */
  @Test
  void describe_betweenHalves_writesApproximately() {
    assertThat(FIST.describe(230)).isEqualTo("约1.5拳");
    assertThat(AVOCADO.describe(70)).isEqualTo("约半个");
  }

  /** 不到四分之一份时折回 0 份，写“不到半拳”而不是“0拳”. */
  @Test
  void describe_belowQuarter_writesLessThanHalf() {
    assertThat(FIST.describe(30)).isEqualTo("不到半拳");
  }

  /** 可选的份数范围由单份 10~1000g 决定：橄榄油 1~50瓷勺，米饭 0.5~6.5拳. */
  @Test
  void unitsRange_mealGramsLimits_boundUnits() {
    assertThat(SPOON.minUnits()).isEqualByComparingTo("1");
    assertThat(SPOON.maxUnits()).isEqualByComparingTo("50");
    assertThat(FIST.minUnits()).isEqualByComparingTo("0.5");
    assertThat(FIST.maxUnits()).isEqualByComparingTo("6.5");
  }

  /** 单位名称去掉首尾空白，每单位克重统一到 0.01g. */
  @Test
  void create_valid_stripsNameAndScalesGrams() {
    PortionUnit unit = unit(" 根 ", "40");

    assertThat(unit.name()).isEqualTo("根");
    assertThat(unit.grams()).isEqualTo(new BigDecimal("40.00"));
  }

  /** 单位名称必填、最多 4 个字且不带数字；每单位克重须在 1~1000g 之间. */
  @Test
  void create_invalid_throws() {
    assertOutOfFood(() -> unit(" ", "40"), "请填写份量单位，如 个、根、碗");
    assertOutOfFood(() -> unit("1根", "40"), "份量单位不要带数字，如填“根”而不是“1根”");
    assertOutOfFood(() -> unit("超大号饭碗", "40"), "份量单位最多 4 个字，当前为 5 个字");
    assertOutOfFood(() -> unit("根", "0"), "每根的克重(g)须在 1~1000 之间，当前为 0");
  }

  /**
   * 构造份量单位.
   *
   * @param name 单位名称.
   * @param grams 每单位克重.
   * @return 份量单位.
   */
  private static PortionUnit unit(String name, String grams) {
    return new PortionUnit(name, new BigDecimal(grams));
  }

  /**
   * 断言抛出 4003 与指定提示.
   *
   * @param action 被测动作.
   * @param message 期望的提示.
   */
  private static void assertOutOfMeal(Runnable action, String message) {
    assertBusiness(action, NutritionErrorCode.MEAL_OUT_OF_RANGE, message);
  }

  /**
   * 断言抛出 4006 与指定提示.
   *
   * @param action 被测动作.
   * @param message 期望的提示.
   */
  private static void assertOutOfFood(Runnable action, String message) {
    assertBusiness(action, NutritionErrorCode.FOOD_OUT_OF_RANGE, message);
  }

  /**
   * 断言抛出指定错误码与提示的业务异常.
   *
   * @param action 被测动作.
   * @param code 期望的错误码.
   * @param message 期望的提示.
   */
  private static void assertBusiness(Runnable action, ErrorCode code, String message) {
    assertThatThrownBy(action::run)
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> {
              assertThat(e.getErrorCode()).isEqualTo(code);
              assertThat(e.getMessage()).isEqualTo(message);
            });
  }
}
