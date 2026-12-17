package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.CustomFoodSpec;
import com.fitcraft.domain.nutrition.Food;
import com.fitcraft.domain.nutrition.FoodRepository;
import com.fitcraft.domain.nutrition.NutritionErrorCode;
import com.fitcraft.domain.shared.BusinessException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 自定义食材用例：用户添加、修改、删除只有自己可见的食材，扩充系统食材库.
 *
 * <p>修改生成新版本并下架旧版本，删除只下架，已记录的餐单按编码仍能找到原来的数据.
 *
 * @author wbh.
 * @since 2026/12/17 17:08:40.
 */
@Service
@RequiredArgsConstructor
public class CustomFoodAppService {

  /** 自定义食材编码前缀，与系统食材编码区分. */
  static final String CODE_PREFIX = "c_";

  /** 编码随机部分的长度（十六进制字符数）. */
  private static final int CODE_RANDOM_LENGTH = 20;

  /** 食材仓储. */
  private final FoodRepository foodRepository;

  /** 食材对象转换. */
  private final FoodAssembler foodAssembler;

  /**
   * 添加自定义食材.
   *
   * @param userId 当前用户 id.
   * @param cmd 食材内容.
   * @return 保存后的食材视图.
   * @throws BusinessException 内容超出范围（4006）、数量已达上限（4007）或重名（4008）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public FoodVo create(Long userId, SaveCustomFoodCmd cmd) {
    CustomFoodSpec spec = foodAssembler.toSpec(cmd);
    Food.checkCustomQuota(foodRepository.countCustom(userId));
    checkNameAvailable(userId, spec.name());
    return foodAssembler.toVo(foodRepository.save(Food.createCustom(newCode(), userId, spec)));
  }

  /**
   * 修改自定义食材：保存为新版本（新编码），旧版本下架.
   *
   * @param userId 当前用户 id.
   * @param code 要修改的食材编码.
   * @param cmd 新的食材内容.
   * @return 新版本的食材视图.
   * @throws BusinessException 不是本人启用中的自定义食材（4002）、内容超出范围（4006）或改成了已有的名称（4008）时.
   */
  @Transactional(rollbackFor = Exception.class)
  public FoodVo revise(Long userId, String code, SaveCustomFoodCmd cmd) {
    Food current = requireOwn(userId, code);
    CustomFoodSpec spec = foodAssembler.toSpec(cmd);
    if (!spec.name().equals(current.getName())) {
      checkNameAvailable(userId, spec.name());
    }
    foodRepository.remove(current);
    return foodAssembler.toVo(foodRepository.save(current.revise(newCode(), spec)));
  }

  /**
   * 删除自定义食材：从食材列表下架，已记录的餐单不受影响.
   *
   * @param userId 当前用户 id.
   * @param code 食材编码.
   * @throws BusinessException 不是本人启用中的自定义食材时（4002）.
   */
  @Transactional(rollbackFor = Exception.class)
  public void delete(Long userId, String code) {
    foodRepository.remove(requireOwn(userId, code));
  }

  /**
   * 取出本人启用中的自定义食材.
   *
   * @param userId 当前用户 id.
   * @param code 食材编码.
   * @return 食材.
   * @throws BusinessException 不存在、已下架、是系统食材或别人的食材时（4002）.
   */
  private Food requireOwn(Long userId, String code) {
    Food food =
        foodRepository
            .findEnabledByCode(code)
            .orElseThrow(
                () -> new BusinessException(NutritionErrorCode.FOOD_NOT_FOUND, "食材不存在或已删除，请刷新后重试"));
    food.checkEditableBy(userId);
    return food;
  }

  /**
   * 校验本人的自定义食材里没有同名的.
   *
   * @param userId 当前用户 id.
   * @param name 食材名称.
   * @throws BusinessException 已有同名食材时（4008）.
   */
  private void checkNameAvailable(Long userId, String name) {
    if (foodRepository.existsCustomName(userId, name)) {
      throw new BusinessException(
          NutritionErrorCode.CUSTOM_FOOD_NAME_TAKEN, "已有名为“" + name + "”的自定义食材，换个名字或修改原来那份");
    }
  }

  /**
   * 生成自定义食材编码：前缀加随机十六进制，全局唯一.
   *
   * @return 食材编码.
   */
  private static String newCode() {
    return CODE_PREFIX
        + UUID.randomUUID().toString().replace("-", "").substring(0, CODE_RANDOM_LENGTH);
  }
}
