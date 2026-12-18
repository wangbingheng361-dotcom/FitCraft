package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.DecimalRange;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * 用户自定义食材的内容：名称、换菜分组、每 100g 营养成分、升糖速度与推荐单份；构造时校验取值范围，并把营养素统一到落库精度（0.1g）.
 *
 * @param name 名称，去掉首尾空白后 1~16 个字.
 * @param swapGroup 等值换菜分组，决定食材大类；不能是放纵食物.
 * @param nutritionPer100g 每 100g 的营养成分.
 * @param glycemicIndex 升糖指数等级.
 * @param defaultGrams 推荐单份克重，单位 g.
 * @param portionUnitName 份量单位，如 根、包；未填时为“份”.
 * @param portionUnitGrams 每个份量单位的克重，单位 g；未填时为推荐单份克重.
 * @author wbh.
 * @since 2026/12/17 17:02:22.
 */
public record CustomFoodSpec(
    String name,
    SwapGroup swapGroup,
    NutritionFacts nutritionPer100g,
    GlycemicIndex glycemicIndex,
    int defaultGrams,
    String portionUnitName,
    BigDecimal portionUnitGrams) {

  /** 名称的最大字数. */
  public static final int MAX_TEXT_LENGTH = 16;

  /** 每 100g 能量上限，单位 kcal（纯油脂约 884）. */
  private static final int MAX_KCAL_PER_100G = 900;

  /** 每 100g 单项营养素的范围，单位 g. */
  private static final DecimalRange GRAMS_PER_100G = DecimalRange.of("0", "100");

  /** 每 100g 钠的范围，单位 mg（食盐约 39000）. */
  private static final DecimalRange SODIUM_MG_PER_100G = DecimalRange.of("0", "40000");

  /** 推荐单份的范围，单位 g，与餐单里的单份克重一致. */
  private static final DecimalRange DEFAULT_GRAMS_RANGE =
      new DecimalRange(
          BigDecimal.valueOf(MealItem.MIN_GRAMS), BigDecimal.valueOf(MealItem.MAX_GRAMS));

  /** 落库营养素的精度. */
  private static final int GRAM_SCALE = 1;

  /** 营养素合计的上限，单位 g. */
  private static final BigDecimal MAX_MACROS_GRAMS = BigDecimal.valueOf(100);

  /**
   * 校验取值范围，统一精度并补全默认的份量单位：不填单位时为“份”，不填每单位克重时为推荐单份.
   *
   * @throws BusinessException 名称、分组、营养成分、推荐单份或份量单位超出合理范围时（4006）.
   */
  public CustomFoodSpec {
    name = requireText(name, "请填写食材名称", "名称");
    if (swapGroup == null || swapGroup == SwapGroup.INDULGE) {
      throw new BusinessException(NutritionErrorCode.FOOD_OUT_OF_RANGE, "请选择放纵食物以外的食材分组");
    }
    Objects.requireNonNull(nutritionPer100g, "nutritionPer100g");
    nutritionPer100g = normalized(nutritionPer100g);
    if (glycemicIndex == null) {
      throw new BusinessException(NutritionErrorCode.FOOD_OUT_OF_RANGE, "请选择升糖速度");
    }
    DEFAULT_GRAMS_RANGE.check(
        BigDecimal.valueOf(defaultGrams), NutritionErrorCode.FOOD_OUT_OF_RANGE, "推荐单份(g)");
    PortionUnit unit =
        new PortionUnit(
            portionUnitName == null || portionUnitName.isBlank()
                ? PortionUnit.DEFAULT_NAME
                : portionUnitName,
            portionUnitGrams == null ? BigDecimal.valueOf(defaultGrams) : portionUnitGrams);
    portionUnitName = unit.name();
    portionUnitGrams = unit.grams();
  }

  /**
   * 份量单位.
   *
   * @return 已校验的份量单位.
   */
  public PortionUnit portionUnit() {
    return new PortionUnit(portionUnitName, portionUnitGrams);
  }

  /**
   * 校验营养成分并统一到 0.1g 精度.
   *
   * @param facts 每 100g 的营养成分.
   * @return 统一精度后的营养成分.
   * @throws BusinessException 某项超出范围或三大营养素合计超过 100g 时（4006）.
   */
  private static NutritionFacts normalized(NutritionFacts facts) {
    if (facts.energyKcal() < 0 || facts.energyKcal() > MAX_KCAL_PER_100G) {
      throw new BusinessException(
          NutritionErrorCode.FOOD_OUT_OF_RANGE,
          "热量(kcal/100g)须在 0~"
              + MAX_KCAL_PER_100G
              + " 之间，当前为 "
              + facts.energyKcal()
              + "；包装上标的是千焦(kJ)时请切换单位");
    }
    Macronutrients macros =
        new Macronutrients(
            checkedGrams(facts.macros().proteinG(), "蛋白质(g/100g)"),
            checkedGrams(facts.macros().carbsG(), "碳水(g/100g)"),
            checkedGrams(facts.macros().fatG(), "脂肪(g/100g)"));
    BigDecimal total = macros.proteinG().add(macros.carbsG()).add(macros.fatG());
    if (total.compareTo(MAX_MACROS_GRAMS) > 0) {
      throw new BusinessException(
          NutritionErrorCode.FOOD_OUT_OF_RANGE,
          "每 100g 的蛋白质、碳水、脂肪合计不能超过 100g，当前为 " + total.toPlainString() + "g");
    }
    SODIUM_MG_PER_100G.check(
        BigDecimal.valueOf(facts.sodiumMg()), NutritionErrorCode.FOOD_OUT_OF_RANGE, "钠(mg/100g)");
    return new NutritionFacts(
        facts.energyKcal(), macros, checkedGrams(facts.fiberG(), "膳食纤维(g/100g)"), facts.sodiumMg());
  }

  /**
   * 校验单项营养素的范围并统一到 0.1g.
   *
   * @param grams 每 100g 的克数.
   * @param label 字段名.
   * @return 统一精度后的克数.
   * @throws BusinessException 超出 0~100g 时（4006）.
   */
  private static BigDecimal checkedGrams(BigDecimal grams, String label) {
    BigDecimal scaled = grams.setScale(GRAM_SCALE, RoundingMode.HALF_UP);
    GRAMS_PER_100G.check(scaled, NutritionErrorCode.FOOD_OUT_OF_RANGE, label);
    return scaled;
  }

  /**
   * 去掉首尾空白并校验字数.
   *
   * @param text 文本.
   * @param blankMessage 为空时的提示.
   * @param label 字段名.
   * @return 去掉首尾空白后的文本.
   * @throws BusinessException 为空或超过 16 个字时（4006）.
   */
  private static String requireText(String text, String blankMessage, String label) {
    String stripped = text == null ? "" : text.strip();
    if (stripped.isEmpty()) {
      throw new BusinessException(NutritionErrorCode.FOOD_OUT_OF_RANGE, blankMessage);
    }
    int length = stripped.codePointCount(0, stripped.length());
    if (length > MAX_TEXT_LENGTH) {
      throw new BusinessException(
          NutritionErrorCode.FOOD_OUT_OF_RANGE,
          label + "最多 " + MAX_TEXT_LENGTH + " 个字，当前为 " + length + " 个字");
    }
    return stripped;
  }
}
