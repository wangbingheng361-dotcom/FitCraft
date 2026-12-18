package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.DecimalRange;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * 份量单位：不称重的用户按“一拳米饭、两个苹果”记录时用的单位，以及每个单位约合的克重.
 *
 * <p>份数按半份调整（0.5、1、1.5…）。份数换算成克重时四舍五入到整克；克重折回份数时取最接近的半份，不是整半份时描述前加“约”.
 *
 * @param name 单位名称，如 拳、个、碗；不带数字.
 * @param grams 每个单位约合的克重，单位 g，精度 0.01g.
 * @author wbh.
 * @since 2026/12/18 00:51:41.
 */
public record PortionUnit(String name, BigDecimal grams) {

  /** 单位名称的最大字数. */
  public static final int MAX_NAME_LENGTH = 4;

  /** 自定义食材不填单位时使用的单位. */
  public static final String DEFAULT_NAME = "份";

  /** 份数的调整步长：半份. */
  private static final BigDecimal HALF = new BigDecimal("0.5");

  /** 份数上限对应的半份个数：最多 50 份，避免小单位的刻度过长. */
  private static final int MAX_HALVES = 100;

  /** 每个单位克重的范围，单位 g，不超过单份克重上限. */
  private static final DecimalRange GRAMS_RANGE =
      new DecimalRange(BigDecimal.ONE, BigDecimal.valueOf(MealItem.MAX_GRAMS));

  /** 每个单位克重的精度：0.01g，让“约12只 160g”这类份量换算回来正好是推荐单份. */
  private static final int GRAMS_SCALE = 2;

  /**
   * 校验单位名称与每单位克重，统一精度.
   *
   * @throws BusinessException 名称为空、带数字、超过 4 个字，或每单位克重不在 1~1000g 之间时（4006）.
   */
  public PortionUnit {
    name = requireName(name);
    Objects.requireNonNull(grams, "grams");
    GRAMS_RANGE.check(grams, NutritionErrorCode.FOOD_OUT_OF_RANGE, "每" + name + "的克重(g)");
    grams = grams.setScale(GRAMS_SCALE, RoundingMode.HALF_UP);
  }

  /**
   * 按份数换算克重.
   *
   * @param units 份数，按半份调整.
   * @return 克重，单位 g，四舍五入到整克.
   * @throws BusinessException 份数不是半份的整数倍，或换算后的克重超出单份 10~1000g 时（4003）.
   */
  public int gramsFor(BigDecimal units) {
    Objects.requireNonNull(units, "units");
    BigDecimal min = minUnits();
    BigDecimal max = maxUnits();
    boolean halfStep = units.remainder(HALF).signum() == 0;
    if (!halfStep || units.compareTo(min) < 0 || units.compareTo(max) > 0) {
      throw new BusinessException(
          NutritionErrorCode.MEAL_OUT_OF_RANGE,
          "按"
              + name
              + "计须在 "
              + plain(min)
              + "~"
              + plain(max)
              + name
              + " 之间，按半"
              + name
              + "调整，当前为 "
              + plain(units)
              + name);
    }
    return roundedGrams(units);
  }

  /**
   * 把克重折回最接近的半份.
   *
   * @param totalGrams 克重，单位 g.
   * @return 份数，精度 0.5；不到四分之一份时为 0.
   */
  public BigDecimal unitsFor(int totalGrams) {
    BigDecimal halves =
        BigDecimal.valueOf(totalGrams)
            .multiply(BigDecimal.TWO)
            .divide(grams, 0, RoundingMode.HALF_UP);
    return halves.multiply(HALF);
  }

  /**
   * 按克重生成份量描述，如 2个、半个、约1.5拳、不到半拳.
   *
   * @param totalGrams 克重，单位 g.
   * @return 份量描述.
   */
  public String describe(int totalGrams) {
    BigDecimal units = unitsFor(totalGrams);
    if (units.signum() == 0) {
      return "不到半" + name;
    }
    String count = units.compareTo(HALF) == 0 ? "半" : plain(units);
    String prefix = roundedGrams(units) == totalGrams ? "" : "约";
    return prefix + count + name;
  }

  /**
   * 可选的最少份数：换算后的克重不低于单份下限 10g.
   *
   * @return 最少份数，精度 0.5.
   */
  public BigDecimal minUnits() {
    return halfUnits(allowedHalves().min().orElseThrow());
  }

  /**
   * 可选的最多份数：换算后的克重不超过单份上限 1000g，且不超过 50 份.
   *
   * @return 最多份数，精度 0.5.
   */
  public BigDecimal maxUnits() {
    return halfUnits(allowedHalves().max().orElseThrow());
  }

  /**
   * 换算后的克重落在单份范围内的半份个数；每单位克重在 1~1000g 之间时不会为空.
   *
   * @return 半份个数，从小到大.
   */
  private IntStream allowedHalves() {
    return IntStream.rangeClosed(1, MAX_HALVES)
        .filter(halves -> {
          int total = roundedGrams(halfUnits(halves));
          return total >= MealItem.MIN_GRAMS && total <= MealItem.MAX_GRAMS;
        });
  }

  /**
   * 份数换算克重，不校验范围.
   *
   * @param units 份数.
   * @return 克重，四舍五入到整克.
   */
  private int roundedGrams(BigDecimal units) {
    return units.multiply(grams).setScale(0, RoundingMode.HALF_UP).intValueExact();
  }

  /**
   * 半份个数转份数.
   *
   * @param halves 半份个数.
   * @return 份数.
   */
  private static BigDecimal halfUnits(int halves) {
    return HALF.multiply(BigDecimal.valueOf(halves));
  }

  /**
   * 份数去掉多余的零，如 1.0 写作 1.
   *
   * @param units 份数.
   * @return 文本.
   */
  private static String plain(BigDecimal units) {
    return units.stripTrailingZeros().toPlainString();
  }

  /**
   * 去掉首尾空白并校验单位名称.
   *
   * @param name 单位名称.
   * @return 去掉首尾空白后的名称.
   * @throws BusinessException 为空、带数字或超过 4 个字时（4006）.
   */
  private static String requireName(String name) {
    String stripped = name == null ? "" : name.strip();
    if (stripped.isEmpty()) {
      throw new BusinessException(NutritionErrorCode.FOOD_OUT_OF_RANGE, "请填写份量单位，如 个、根、碗");
    }
    if (stripped.codePoints().anyMatch(Character::isDigit)) {
      throw new BusinessException(NutritionErrorCode.FOOD_OUT_OF_RANGE, "份量单位不要带数字，如填“根”而不是“1根”");
    }
    int length = stripped.codePointCount(0, stripped.length());
    if (length > MAX_NAME_LENGTH) {
      throw new BusinessException(
          NutritionErrorCode.FOOD_OUT_OF_RANGE,
          "份量单位最多 " + MAX_NAME_LENGTH + " 个字，当前为 " + length + " 个字");
    }
    return stripped;
  }
}
