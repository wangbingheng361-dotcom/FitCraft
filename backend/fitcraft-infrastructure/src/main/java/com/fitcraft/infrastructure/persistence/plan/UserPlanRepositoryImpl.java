package com.fitcraft.infrastructure.persistence.plan;

import static com.fitcraft.infrastructure.persistence.plan.table.UserPlanRowTableDef.USER_PLAN_ROW;

import com.fitcraft.domain.plan.UserPlan;
import com.fitcraft.domain.plan.UserPlanRepository;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 用户方案仓储的 MyBatis-Flex 实现.
 *
 * @author wbh.
 * @since 2026/12/16 23:02:40.
 */
@Repository
@RequiredArgsConstructor
public class UserPlanRepositoryImpl implements UserPlanRepository {

  /** user_plan Mapper. */
  private final UserPlanMapper userPlanMapper;

  /** 领域模型与 Row 的转换. */
  private final PlanRowConverter converter;

  /**
   * 查找用户的方案.
   *
   * @param userId 用户 id.
   * @return 用户方案；从未启用过时为空.
   */
  @Override
  public Optional<UserPlan> findByUserId(Long userId) {
    QueryWrapper query = QueryWrapper.create().where(USER_PLAN_ROW.USER_ID.eq(userId));
    return Optional.ofNullable(userPlanMapper.selectOneByQuery(query)).map(converter::toUserPlan);
  }

  /**
   * 保存用户方案：无主键时新增，有主键时全列更新（切换为自定义方案或重新启用时同步把来源编码、结束日期写为 null）.
   *
   * @param plan 用户方案.
   * @return 持久化后的用户方案.
   */
  @Override
  public UserPlan save(UserPlan plan) {
    UserPlanRow row = converter.toRow(plan);
    if (row.getId() == null) {
      userPlanMapper.insertSelective(row);
    } else {
      userPlanMapper.update(row, false);
    }
    return converter.toUserPlan(row);
  }
}
