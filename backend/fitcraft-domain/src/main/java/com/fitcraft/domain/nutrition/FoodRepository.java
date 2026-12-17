package com.fitcraft.domain.nutrition;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 食材仓储端口，实现位于 infrastructure 层.
 *
 * @author wbh.
 * @since 2026/12/15 05:16:05.
 */
public interface FoodRepository {

  /**
   * 查询某位用户能看到的启用中食材：全部系统食材加上本人的自定义食材；自定义食材在前（按添加顺序），系统食材按运营排序.
   *
   * @param userId 用户 id.
   * @param category 食材大类；为 null 时返回全部大类.
   * @return 食材列表，没有数据时为空列表.
   */
  List<Food> findVisibleTo(Long userId, FoodCategory category);

  /**
   * 按编码批量查询食材（含已下架的、含所有用户的自定义食材），用于还原已记录的餐单；面向用户的场景要再按 {@link Food#isVisibleTo} 过滤.
   *
   * @param codes 食材编码.
   * @return 查到的食材；编码不存在时不返回对应项.
   */
  List<Food> findByCodes(Collection<String> codes);

  /**
   * 按编码查询启用中的食材（不限所属用户），用于修改、删除前的校验.
   *
   * @param code 食材编码.
   * @return 食材；不存在或已下架时为空.
   */
  Optional<Food> findEnabledByCode(String code);

  /**
   * 统计用户启用中的自定义食材数.
   *
   * @param ownerUserId 用户 id.
   * @return 数量.
   */
  int countCustom(Long ownerUserId);

  /**
   * 判断用户启用中的自定义食材里是否已有该名称.
   *
   * @param ownerUserId 用户 id.
   * @param name 食材名称.
   * @return 已有同名食材时为 true.
   */
  boolean existsCustomName(Long ownerUserId, String name);

  /**
   * 保存新的自定义食材；食材保存后内容不再修改，修改走新版本（见 {@link Food#revise}）.
   *
   * @param food 未持久化的自定义食材.
   * @return 带主键的食材.
   */
  Food save(Food food);

  /**
   * 下架自定义食材：不再出现在食材列表里，已记录的餐单仍能按编码找到它.
   *
   * @param food 已持久化的自定义食材.
   */
  void remove(Food food);
}
