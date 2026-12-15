package com.fitcraft.domain.body;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.DecimalRange;
import java.math.BigDecimal;
import java.time.Year;
import java.util.Objects;

/**
 * 相对稳定的个人基础信息：性别、出生年份与身高.
 *
 * <p>只存出生年份而不存年龄，年龄在计算时按当年推算，避免档案随时间失真.
 *
 * @param gender 生理性别.
 * @param birthYear 出生年份，如 1999.
 * @param heightCm 身高，单位 cm，保留 1 位小数.
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
public record PersonalInfo(Gender gender, int birthYear, BigDecimal heightCm) {

  /** 身高合理范围，单位 cm. */
  private static final DecimalRange HEIGHT_CM_RANGE = DecimalRange.of("100", "250");

  /** 代谢公式适用的最小年龄，未成年人需在监护下使用. */
  private static final int MIN_AGE = 14;

  /** 代谢公式适用的最大年龄. */
  private static final int MAX_AGE = 80;

  /** 校验性别、身高必填，身高统一为 1 位小数后落在合理范围. */
  public PersonalInfo {
    Objects.requireNonNull(gender, "gender");
    Objects.requireNonNull(heightCm, "heightCm");
    heightCm = MeasurementPrecision.normalize(heightCm);
    HEIGHT_CM_RANGE.check(heightCm, BodyErrorCode.MEASUREMENT_OUT_OF_RANGE, "身高(cm)");
  }

  /**
   * 创建个人信息并校验年龄落在代谢公式适用范围，新建或修改档案时使用.
   *
   * @param gender 生理性别.
   * @param birthYear 出生年份.
   * @param heightCm 身高，单位 cm.
   * @param currentYear 当前年份，由调用方从注入的时钟取得.
   * @return 个人信息.
   * @throws BusinessException 年龄超出 14–80 岁时.
   */
  public static PersonalInfo of(
      Gender gender, int birthYear, BigDecimal heightCm, Year currentYear) {
    PersonalInfo info = new PersonalInfo(gender, birthYear, heightCm);
    int age = info.ageAt(currentYear);
    if (age < MIN_AGE || age > MAX_AGE) {
      throw new BusinessException(
          BodyErrorCode.AGE_OUT_OF_RANGE,
          "年龄须在 " + MIN_AGE + "~" + MAX_AGE + " 岁之间，当前出生年份 " + birthYear);
    }
    return info;
  }

  /**
   * 返回指定年份时的周岁年龄（按年份差近似，不区分生日先后）.
   *
   * @param year 计算所用的年份.
   * @return 年龄，单位岁.
   */
  public int ageAt(Year year) {
    return year.getValue() - birthYear;
  }
}
