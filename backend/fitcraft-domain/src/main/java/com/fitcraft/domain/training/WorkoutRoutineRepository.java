package com.fitcraft.domain.training;

import java.util.List;
import java.util.Optional;

/**
 * 训练课仓储：动作库是只读参考数据，由迁移脚本维护.
 *
 * @author wbh.
 * @since 2026/12/17 00:12:40.
 */
public interface WorkoutRoutineRepository {

  /**
   * 查询全部训练课.
   *
   * @return 训练课，按 {@link WorkoutType} 的声明顺序排列；没有动作的类型不返回.
   */
  List<WorkoutRoutine> findAll();

  /**
   * 查询某一训练类型的训练课.
   *
   * @param type 训练类型.
   * @return 训练课；动作库里没有该类型时为空.
   */
  Optional<WorkoutRoutine> findByType(WorkoutType type);
}
