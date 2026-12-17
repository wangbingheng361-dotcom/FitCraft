package com.fitcraft.application.training;

import com.fitcraft.application.body.BodyProfileAppService;
import com.fitcraft.domain.body.Injury;
import com.fitcraft.domain.shared.BusinessException;
import com.fitcraft.domain.training.TrainingErrorCode;
import com.fitcraft.domain.training.WorkoutRoutineRepository;
import com.fitcraft.domain.training.WorkoutType;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 训练课查询用例：按当前用户勾选的伤病，把动作换成通用安全的替代动作并附上安全提示；当天该练哪一课由方案的今日目标给出.
 *
 * @author wbh.
 * @since 2026/12/17 00:30:20.
 */
@Service
@RequiredArgsConstructor
public class WorkoutRoutineQueryService {

  /** 训练课仓储. */
  private final WorkoutRoutineRepository workoutRoutineRepository;

  /** 训练对象转换. */
  private final TrainingAssembler trainingAssembler;

  /** 身体档案用例，提供用户勾选的伤病. */
  private final BodyProfileAppService bodyProfileAppService;

  /**
   * 查询全部训练课.
   *
   * @param userId 当前用户 id.
   * @return 训练课视图，按训练类型的声明顺序排列.
   */
  public List<WorkoutRoutineVo> listRoutines(Long userId) {
    Set<Injury> injuries = bodyProfileAppService.findInjuries(userId);
    return trainingAssembler.toVos(
        workoutRoutineRepository.findAll().stream()
            .map(routine -> routine.adaptedFor(injuries))
            .toList());
  }

  /**
   * 查询某一训练类型的训练课.
   *
   * @param userId 当前用户 id.
   * @param type 训练类型.
   * @return 训练课视图.
   * @throws BusinessException 动作库里没有该类型时，错误码为 ROUTINE_NOT_FOUND.
   */
  public WorkoutRoutineVo getRoutine(Long userId, WorkoutType type) {
    Set<Injury> injuries = bodyProfileAppService.findInjuries(userId);
    return workoutRoutineRepository
        .findByType(type)
        .map(routine -> trainingAssembler.toVo(routine.adaptedFor(injuries)))
        .orElseThrow(() -> new BusinessException(TrainingErrorCode.ROUTINE_NOT_FOUND));
  }
}
