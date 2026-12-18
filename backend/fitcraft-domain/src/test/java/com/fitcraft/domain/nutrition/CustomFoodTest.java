package com.fitcraft.domain.nutrition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.ErrorCode;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * 用户自定义食材测试：{@link CustomFoodSpec} 的取值校验，{@link Food} 的可见范围、修改权限与数量上限，以及千焦换算.
 *
 * @author wbh.
 * @since 2026/12/17 17:03:13.
 */
class CustomFoodTest {

  /** 食材所属用户. */
  private static final Long OWNER = 7L;

  /** 另一位用户. */
  private static final Long OTHER = 8L;

  /**
   * 合法的自制鸡肉丸：每 100g 150 kcal、蛋白 20.25g、碳水 5g、脂肪 5.5g、纤维 0.8g、钠 300mg，推荐单份 120g.
   *
   * @return 食材内容.
   */
  private static CustomFoodSpec meatballs() {
    return spec(" 自制鸡肉丸 ", SwapGroup.LEAN_PROTEIN, 150, "20.25/5/5.5");
  }

  /** 创建自定义食材：名称去掉首尾空白，大类由换菜分组决定，营养素统一到 0.1g，未填份量单位时 1份即推荐单份 120g. */
  @Test
  void createCustom_validSpec_derivesCategoryAndDefaults() {
    Food food = Food.createCustom("c_meatballs", OWNER, meatballs());

    assertThat(food.getName()).isEqualTo("自制鸡肉丸");
    assertThat(food.getCategory()).isEqualTo(FoodCategory.PROTEIN);
    assertThat(food.getNutritionPer100g().macros().proteinG()).isEqualByComparingTo("20.3");
    assertThat(food.getPortionUnit()).isEqualTo(new PortionUnit("份", new BigDecimal("120")));
    assertThat(food.describePortion(120)).isEqualTo("1份");
    assertThat(food.isCustom()).isTrue();
    assertThat(food.defaultPortionNutrition().energyKcal()).isEqualTo(180);
  }

  /** 包装上常见的千焦按 4.184 换算成千卡并四舍五入：1550 kJ 约 370 kcal. */
  @Test
  void toKcal_kilojoules_convertsAndRounds() {
    assertThat(EnergyUnit.KJ.toKcal(new BigDecimal("1550"))).isEqualTo(370);
    assertThat(EnergyUnit.KCAL.toKcal(new BigDecimal("369.5"))).isEqualTo(370);
  }

  /** 热量超过 900 kcal/100g 时提示可能填成了千焦. */
  @Test
  void spec_energyAbove900_hintsKilojoules() {
    assertOutOfRange(
        () -> spec("燕麦脆", SwapGroup.STAPLE_DRY, 1550, "10/60/15"),
        "热量(kcal/100g)须在 0~900 之间，当前为 1550；包装上标的是千焦(kJ)时请切换单位");
  }

  /** 每 100g 的三大营养素合计不能超过 100g. */
  @Test
  void spec_macrosAbove100g_throws() {
    assertOutOfRange(
        () -> spec("蛋白棒", SwapGroup.LEAN_PROTEIN, 400, "40/50/20"),
        "每 100g 的蛋白质、碳水、脂肪合计不能超过 100g，当前为 110.0g");
  }

  /** 放纵食物分组只用于系统食材，自定义食材不能选. */
  @Test
  void spec_indulgeGroup_throws() {
    assertOutOfRange(() -> spec("炸串", SwapGroup.INDULGE, 300, "10/20/20"), "请选择放纵食物以外的食材分组");
  }

  /** 名称不能为空，也不能超过 16 个字. */
  @Test
  void spec_invalidName_throws() {
    assertOutOfRange(() -> spec("  ", SwapGroup.STAPLE, 100, "1/20/1"), "请填写食材名称");
    assertOutOfRange(
        () -> spec("超长名字".repeat(5), SwapGroup.STAPLE, 100, "1/20/1"), "名称最多 16 个字，当前为 20 个字");
  }

  /** 填了份量单位而没填每单位克重时，1个单位即推荐单份：鸡肉丸按“个”记，1个 120g. */
  @Test
  void spec_unitWithoutGrams_usesDefaultGrams() {
    CustomFoodSpec spec =
        new CustomFoodSpec(
            "自制鸡肉丸",
            SwapGroup.LEAN_PROTEIN,
            new NutritionFacts(
                150,
                new Macronutrients(BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE),
                BigDecimal.ZERO,
                300),
            GlycemicIndex.LOW,
            120,
            " 个 ",
            null);

    assertThat(spec.portionUnit()).isEqualTo(new PortionUnit("个", new BigDecimal("120")));
  }

  /** 份量单位带数字时提示只填单位. */
  @Test
  void spec_unitWithDigits_throws() {
    assertOutOfRange(
        () ->
            new CustomFoodSpec(
                "自制鸡肉丸",
                SwapGroup.LEAN_PROTEIN,
                new NutritionFacts(
                    150,
                    new Macronutrients(BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE),
                    BigDecimal.ZERO,
                    300),
                GlycemicIndex.LOW,
                120,
                "2个",
                new BigDecimal("60")),
        "份量单位不要带数字，如填“根”而不是“1根”");
  }

  /** 系统食材所有人可见；自定义食材只有本人可见. */
  @Test
  void isVisibleTo_customFood_onlyOwner() {
    Food custom = Food.createCustom("c_meatballs", OWNER, meatballs());

    assertThat(custom.isVisibleTo(OWNER)).isTrue();
    assertThat(custom.isVisibleTo(OTHER)).isFalse();
    assertThat(FoodCatalogFixtures.food("brown_rice").isVisibleTo(OTHER)).isTrue();
  }

  /** 只能修改或删除本人的自定义食材，系统食材和别人的食材都按“不存在”处理. */
  @Test
  void checkEditableBy_notOwnCustomFood_throwsNotFound() {
    Food custom = Food.createCustom("c_meatballs", OWNER, meatballs());

    assertThatCode(() -> custom.checkEditableBy(OWNER)).doesNotThrowAnyException();
    assertNotFound(() -> custom.checkEditableBy(OTHER));
    assertNotFound(() -> FoodCatalogFixtures.food("brown_rice").checkEditableBy(OWNER));
  }

  /** 修改自定义食材生成新编码的新版本，所属用户不变，已记录的餐单仍引用旧版本. */
  @Test
  void revise_newSpec_newCodeSameOwner() {
    Food custom = Food.createCustom("c_meatballs", OWNER, meatballs());

    Food updated =
        custom.revise("c_meatballs2", spec("自制牛肉丸", SwapGroup.LEAN_PROTEIN, 180, "18/6/9"));

    assertThat(updated.getId()).isNull();
    assertThat(updated.getCode()).isEqualTo("c_meatballs2");
    assertThat(updated.getOwnerUserId()).isEqualTo(OWNER);
    assertThat(updated.getName()).isEqualTo("自制牛肉丸");
    assertThat(updated.getNutritionPer100g().energyKcal()).isEqualTo(180);
  }

  /** 系统食材不能走修改流程. */
  @Test
  void revise_systemFood_throws() {
    Food rice = FoodCatalogFixtures.food("brown_rice");

    assertThatThrownBy(() -> rice.revise("c_rice", meatballs()))
        .isInstanceOf(IllegalStateException.class);
  }

  /** 每人最多 200 种自定义食材. */
  @Test
  void checkCustomQuota_atLimit_throws() {
    assertThatCode(() -> Food.checkCustomQuota(199)).doesNotThrowAnyException();
    assertThatThrownBy(() -> Food.checkCustomQuota(200))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> {
              assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.CUSTOM_FOOD_LIMIT_REACHED);
              assertThat(e.getMessage()).isEqualTo("自定义食材最多 200 种，请先删除不再使用的");
            });
  }

  /** 种子食材的大类都与换菜分组决定的大类一致. */
  @Test
  void swapGroupCategory_seedCatalog_matchesFoodCategory() {
    assertThat(FoodCatalogFixtures.CATALOG)
        .allSatisfy(
            food -> assertThat(food.getSwapGroup().category()).isEqualTo(food.getCategory()));
  }

  /**
   * 构造自定义食材内容：纤维 0.8g、钠 300mg、低 GI、推荐单份 120g、不填手掌估算.
   *
   * @param name 名称.
   * @param swapGroup 换菜分组.
   * @param kcal 每 100g 热量.
   * @param macros 每 100g 的蛋白质/碳水/脂肪克数，如 20.25/5/5.5.
   * @return 食材内容.
   */
  private static CustomFoodSpec spec(String name, SwapGroup swapGroup, int kcal, String macros) {
    String[] grams = macros.split("/");
    Macronutrients facts =
        new Macronutrients(
            new BigDecimal(grams[0]), new BigDecimal(grams[1]), new BigDecimal(grams[2]));
    return new CustomFoodSpec(
        name,
        swapGroup,
        new NutritionFacts(kcal, facts, new BigDecimal("0.8"), 300),
        GlycemicIndex.LOW,
        120,
        null,
        null);
  }

  /**
   * 断言抛出 4006 与指定提示.
   *
   * @param action 被测动作.
   * @param message 期望的提示.
   */
  private static void assertOutOfRange(Runnable action, String message) {
    assertBusiness(action, NutritionErrorCode.FOOD_OUT_OF_RANGE, message);
  }

  /**
   * 断言抛出 4002 与“只能修改或删除自己添加的食材”.
   *
   * @param action 被测动作.
   */
  private static void assertNotFound(Runnable action) {
    assertBusiness(action, NutritionErrorCode.FOOD_NOT_FOUND, "只能修改或删除自己添加的食材");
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
