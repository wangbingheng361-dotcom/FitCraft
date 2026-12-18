package com.fitcraft.domain.nutrition;

import com.fitcraft.domain.shared.BusinessException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 食材聚合根：食材库中的一条食材，营养成分按每 100g 记录.
 *
 * <p>系统食材由运营维护，所有用户可见、只读；用户也可以添加自定义食材（{@link #createCustom}），只有本人可见、可修改和删除. {@code builder()}
 * 供仓储重建与种子数据使用.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class Food {

  /** 每位用户最多保存的自定义食材数. */
  public static final int MAX_CUSTOM_FOODS = 200;

  /** 食材主键. */
  private final Long id;

  /** 食材业务编码，如 brown_rice；前端据此定位食材图片. */
  private final String code;

  /** 食材名称，如 糙米饭. */
  private final String name;

  /** 食材大类. */
  private final FoodCategory category;

  /** 等值换菜分组. */
  private final SwapGroup swapGroup;

  /** 每 100g 的营养成分. */
  private final NutritionFacts nutritionPer100g;

  /** 升糖指数等级. */
  private final GlycemicIndex glycemicIndex;

  /** 推荐单份克重，单位 g. */
  private final int defaultGrams;

  /** 份量单位，如 1拳约 150g，供不称重的用户按份数记录与估算. */
  private final PortionUnit portionUnit;

  /** 展示标签，如 低GI、高蛋白. */
  private final List<String> tags;

  /** 放纵食物预警；普通食材为 null. */
  private final FoodWarning warning;

  /** 自定义食材的所属用户 id；系统食材为 null. */
  private final Long ownerUserId;

  /**
   * 创建用户自定义食材：大类由换菜分组决定，不带展示标签与放纵预警.
   *
   * @param code 食材编码，由应用层生成，全局唯一.
   * @param ownerUserId 所属用户 id.
   * @param spec 食材内容，已校验取值范围.
   * @return 未持久化的自定义食材.
   */
  public static Food createCustom(String code, Long ownerUserId, CustomFoodSpec spec) {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(ownerUserId, "ownerUserId");
    return fromSpec(code, ownerUserId, spec);
  }

  /**
   * 修改自定义食材：生成一个新版本（新编码、同一所属用户），旧版本由调用方下架.
   *
   * <p>饮食记录按食材编码引用食材，原地修改会让已记录的餐单营养跟着变；换成新版本后，已记录的餐单保持原来的数据，之后添加的才用新数据.
   *
   * @param newCode 新版本的食材编码.
   * @param spec 新的食材内容.
   * @return 未持久化的新版本.
   * @throws IllegalStateException 修改系统食材时（应先用 {@link #checkEditableBy} 校验）.
   */
  public Food revise(String newCode, CustomFoodSpec spec) {
    if (!isCustom()) {
      throw new IllegalStateException("系统食材不能修改: " + code);
    }
    return createCustom(newCode, ownerUserId, spec);
  }

  /**
   * 判断是否为用户自定义食材.
   *
   * @return 有所属用户时为 true.
   */
  public boolean isCustom() {
    return ownerUserId != null;
  }

  /**
   * 判断某位用户能否看到并使用这份食材：系统食材所有人可见，自定义食材只有本人可见.
   *
   * @param userId 用户 id.
   * @return 可见时为 true.
   */
  public boolean isVisibleTo(Long userId) {
    return !isCustom() || ownerUserId.equals(userId);
  }

  /**
   * 校验某位用户能否修改或删除这份食材：只能是本人的自定义食材.
   *
   * @param userId 用户 id.
   * @throws BusinessException 是系统食材或别人的自定义食材时（4002，不透露别人的食材是否存在）.
   */
  public void checkEditableBy(Long userId) {
    if (!isCustom() || !ownerUserId.equals(userId)) {
      throw new BusinessException(NutritionErrorCode.FOOD_NOT_FOUND, "只能修改或删除自己添加的食材");
    }
  }

  /**
   * 校验还能否再添加自定义食材.
   *
   * @param ownedCount 用户现有的自定义食材数.
   * @throws BusinessException 已达 200 种时（4007）.
   */
  public static void checkCustomQuota(int ownedCount) {
    if (ownedCount >= MAX_CUSTOM_FOODS) {
      throw new BusinessException(
          NutritionErrorCode.CUSTOM_FOOD_LIMIT_REACHED,
          "自定义食材最多 " + MAX_CUSTOM_FOODS + " 种，请先删除不再使用的");
    }
  }

  /**
   * 按自定义内容构造未持久化的食材.
   *
   * @param code 食材编码.
   * @param ownerUserId 所属用户 id.
   * @param spec 食材内容.
   * @return 食材.
   */
  private static Food fromSpec(String code, Long ownerUserId, CustomFoodSpec spec) {
    return Food.builder()
        .code(code)
        .name(spec.name())
        .category(spec.swapGroup().category())
        .swapGroup(spec.swapGroup())
        .nutritionPer100g(spec.nutritionPer100g())
        .glycemicIndex(spec.glycemicIndex())
        .defaultGrams(spec.defaultGrams())
        .portionUnit(spec.portionUnit())
        .tags(List.of())
        .ownerUserId(ownerUserId)
        .build();
  }

  /**
   * 计算指定克重的营养成分.
   *
   * @param grams 实际克重.
   * @return 该克重对应的营养成分.
   */
  public NutritionFacts nutritionFor(int grams) {
    return nutritionPer100g.forGrams(grams);
  }

  /**
   * 按克重生成份量描述，如 1拳、约1.5拳、半个.
   *
   * @param grams 克重，单位 g.
   * @return 份量描述.
   */
  public String describePortion(int grams) {
    return portionUnit.describe(grams);
  }

  /**
   * 按份数换算克重，如 1.5拳米饭为 225g.
   *
   * @param units 份数，按半份调整.
   * @return 克重，单位 g.
   * @throws BusinessException 份数不是半份的整数倍或超出可选范围时（4003）.
   */
  public int gramsForUnits(BigDecimal units) {
    return portionUnit.gramsFor(units);
  }

  /**
   * 计算推荐单份的营养成分.
   *
   * @return 按推荐单份克重折算的营养成分.
   */
  public NutritionFacts defaultPortionNutrition() {
    return nutritionFor(defaultGrams);
  }

  /**
   * 判断是否为放纵食物.
   *
   * @return 带预警标记时返回 true.
   */
  public boolean isIndulgence() {
    return warning != null;
  }
}
