package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.FoodCategory;
import com.fitcraft.domain.nutrition.FoodRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 食材库查询用例.
 *
 * <p>食材库规模在百级，直接查库即可；出现真实性能问题前不加缓存（java-style §11）.
 *
 * @author wbh.
 * @since 2026/12/15 05:44:20.
 */
@Service
@RequiredArgsConstructor
public class FoodQueryService {

  /** 食材仓储. */
  private final FoodRepository foodRepository;

  /** 食材对象转换. */
  private final FoodAssembler foodAssembler;

  /**
   * 查询用户能看到的启用中食材：系统食材加上本人的自定义食材.
   *
   * @param userId 当前用户 id.
   * @param category 食材大类；为 null 时返回全部.
   * @return 食材视图列表.
   */
  public List<FoodVo> listFoods(Long userId, FoodCategory category) {
    return foodAssembler.toVos(foodRepository.findVisibleTo(userId, category));
  }
}
