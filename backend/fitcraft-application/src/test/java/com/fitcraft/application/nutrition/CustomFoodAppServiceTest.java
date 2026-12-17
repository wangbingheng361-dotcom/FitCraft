package com.fitcraft.application.nutrition;

import static com.fitcraft.application.nutrition.DietTestFixtures.OTHER_USER_ID;
import static com.fitcraft.application.nutrition.DietTestFixtures.customMeatballs;
import static com.fitcraft.application.plan.PlanTestFixtures.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitcraft.domain.nutrition.EnergyUnit;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.GlycemicIndex;
import com.fitcraft.domain.nutrition.NutritionErrorCode;
import com.fitcraft.domain.nutrition.SwapGroup;
import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.shared.ErrorCode;
import java.math.BigDecimal;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 自定义食材用例测试：添加、修改（新版本）、删除，以及只能操作本人的食材.
 *
 * @author wbh.
 * @since 2026/12/17 17:10:43.
 */
@ExtendWith(MockitoExtension.class)
class CustomFoodAppServiceTest {

  /** 食材仓储. */
  @Mock private FoodRepository foodRepository;

  /** 被测服务. */
  private CustomFoodAppService service;

  /** 组装被测服务：MapStruct 生成的转换器. */
  @BeforeEach
  void setUp() {
    service = new CustomFoodAppService(foodRepository, new FoodAssemblerImpl());
  }

  /** 按包装上的千焦添加：换算成 370 kcal，生成 c_ 开头的编码并归属当前用户，返回的视图标明是自定义食材. */
  @Test
  void create_kilojoulePackage_savesOwnedFoodWithGeneratedCode() {
    when(foodRepository.countCustom(USER_ID)).thenReturn(3);
    when(foodRepository.existsCustomName(USER_ID, "燕麦能量棒")).thenReturn(false);
    when(foodRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    SaveCustomFoodCmd cmd = cmd("燕麦能量棒");
    cmd.setSwapGroup(SwapGroup.STAPLE_DRY);
    cmd.setEnergy(new BigDecimal("1550"));
    cmd.setEnergyUnit(EnergyUnit.KJ);

    FoodVo vo = service.create(USER_ID, cmd);

    ArgumentCaptor<Food> saved = ArgumentCaptor.forClass(Food.class);
    verify(foodRepository).save(saved.capture());
    assertThat(saved.getValue().getCode()).matches("c_[0-9a-f]{20}");
    assertThat(saved.getValue().getOwnerUserId()).isEqualTo(USER_ID);
    assertThat(vo.custom()).isTrue();
    assertThat(vo.category()).isEqualTo(FoodCategory.CARB);
    assertThat(vo.per100g().energyKcal()).isEqualTo(370);
    assertThat(vo.defaultPortion().energyKcal()).isEqualTo(444);
  }

  /** 已有 200 种自定义食材时不再添加. */
  @Test
  void create_atQuota_throwsLimitReached() {
    when(foodRepository.countCustom(USER_ID)).thenReturn(200);

    assertBusiness(
        () -> service.create(USER_ID, cmd("自制鸡肉丸")), NutritionErrorCode.CUSTOM_FOOD_LIMIT_REACHED);
    verify(foodRepository, never()).save(any());
  }

  /** 与本人已有的自定义食材重名时提示换名字或修改原来那份. */
  @Test
  void create_duplicateName_throwsNameTaken() {
    when(foodRepository.countCustom(USER_ID)).thenReturn(3);
    when(foodRepository.existsCustomName(USER_ID, "自制鸡肉丸")).thenReturn(true);

    assertThatThrownBy(() -> service.create(USER_ID, cmd(" 自制鸡肉丸 ")))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> {
              assertThat(e.getErrorCode()).isEqualTo(NutritionErrorCode.CUSTOM_FOOD_NAME_TAKEN);
              assertThat(e.getMessage()).isEqualTo("已有名为“自制鸡肉丸”的自定义食材，换个名字或修改原来那份");
            });
    verify(foodRepository, never()).save(any());
  }

  /** 修改本人的食材：旧版本下架，保存新编码的新版本；名称没变时不查重名. */
  @Test
  void revise_ownFoodSameName_removesOldAndSavesNewVersion() {
    Food current = customMeatballs(USER_ID);
    when(foodRepository.findEnabledByCode("c_meatballs")).thenReturn(Optional.of(current));
    when(foodRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    SaveCustomFoodCmd cmd = cmd("自制鸡肉丸");
    cmd.setEnergy(new BigDecimal("165"));

    FoodVo vo = service.revise(USER_ID, "c_meatballs", cmd);

    verify(foodRepository).remove(current);
    verify(foodRepository, never()).existsCustomName(any(), anyString());
    assertThat(vo.code()).startsWith("c_").isNotEqualTo("c_meatballs");
    assertThat(vo.per100g().energyKcal()).isEqualTo(165);
  }

  /** 改成本人另一份食材的名称时拒绝，不下架旧版本. */
  @Test
  void revise_renamedToTakenName_throwsNameTaken() {
    when(foodRepository.findEnabledByCode("c_meatballs"))
        .thenReturn(Optional.of(customMeatballs(USER_ID)));
    when(foodRepository.existsCustomName(USER_ID, "自制牛肉丸")).thenReturn(true);

    assertBusiness(
        () -> service.revise(USER_ID, "c_meatballs", cmd("自制牛肉丸")),
        NutritionErrorCode.CUSTOM_FOOD_NAME_TAKEN);
    verify(foodRepository, never()).remove(any());
  }

  /** 不能修改别人的自定义食材，按不存在处理. */
  @Test
  void revise_otherUsersFood_throwsFoodNotFound() {
    when(foodRepository.findEnabledByCode("c_meatballs"))
        .thenReturn(Optional.of(customMeatballs(OTHER_USER_ID)));

    assertBusiness(
        () -> service.revise(USER_ID, "c_meatballs", cmd("自制鸡肉丸")),
        NutritionErrorCode.FOOD_NOT_FOUND);
    verify(foodRepository, never()).save(any());
  }

  /** 删除本人的食材：只下架. */
  @Test
  void delete_ownFood_removes() {
    Food current = customMeatballs(USER_ID);
    when(foodRepository.findEnabledByCode("c_meatballs")).thenReturn(Optional.of(current));

    service.delete(USER_ID, "c_meatballs");

    verify(foodRepository).remove(current);
  }

  /** 已删除或不存在的食材提示刷新. */
  @Test
  void delete_missingFood_throwsFoodNotFound() {
    when(foodRepository.findEnabledByCode("c_gone")).thenReturn(Optional.empty());

    assertBusiness(() -> service.delete(USER_ID, "c_gone"), NutritionErrorCode.FOOD_NOT_FOUND);
    verify(foodRepository, never()).remove(any());
  }

  /**
   * 合法的入参：低脂蛋白，每 100g 150 kcal、蛋白 20.3g、碳水 5g、脂肪 5.5g、钠 300mg，推荐单份 120g，膳食纤维不填.
   *
   * @param name 食材名称.
   * @return 入参.
   */
  private static SaveCustomFoodCmd cmd(String name) {
    return SaveCustomFoodCmd.builder()
        .name(name)
        .swapGroup(SwapGroup.LEAN_PROTEIN)
        .energy(new BigDecimal("150"))
        .energyUnit(EnergyUnit.KCAL)
        .proteinG(new BigDecimal("20.3"))
        .carbsG(new BigDecimal("5"))
        .fatG(new BigDecimal("5.5"))
        .sodiumMg(300)
        .glycemicIndex(GlycemicIndex.LOW)
        .defaultGrams(120)
        .build();
  }

  /**
   * 断言抛出指定错误码的业务异常.
   *
   * @param action 被测动作.
   * @param code 期望的错误码.
   */
  private static void assertBusiness(ThrowingCallable action, ErrorCode code) {
    assertThatThrownBy(action)
        .isInstanceOfSatisfying(
            BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo(code));
  }
}
