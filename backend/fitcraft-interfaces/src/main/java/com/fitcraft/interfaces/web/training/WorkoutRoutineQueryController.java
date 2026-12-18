package com.fitcraft.interfaces.web.training;

import com.fitcraft.application.training.WorkoutRoutineQueryService;
import com.fitcraft.application.training.WorkoutRoutineVo;
import com.fitcraft.domain.training.WorkoutType;
import com.fitcraft.interfaces.web.auth.CurrentUser;
import com.fitcraft.interfaces.web.shared.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 训练课读接口：动作库与单个训练课，动作按当前用户的伤病替换为通用安全的替代动作；当天该练哪一课以 {@code GET /api/v1/plan/today} 的建议训练为准.
 *
 * @author wbh.
 * @since 2026/12/17 00:30:20.
 */
@Tag(name = "训练")
@RestController
@RequestMapping("/api/v1/training")
@RequiredArgsConstructor
public class WorkoutRoutineQueryController {

  /** 训练课查询用例. */
  private final WorkoutRoutineQueryService workoutRoutineQueryService;

  /**
   * 查询动作库.
   *
   * @param userId 当前用户 id.
   * @return 全部训练课，按训练类型的声明顺序排列.
   */
  @Operation(summary = "动作库")
  @GetMapping("/routines")
  public Result<List<WorkoutRoutineVo>> listRoutines(
      @Parameter(hidden = true) @CurrentUser Long userId) {
    return Result.success(workoutRoutineQueryService.listRoutines(userId));
  }

  /**
   * 查询某一训练类型的训练课.
   *
   * @param userId 当前用户 id.
   * @param type 训练类型枚举名，如 LOW_CARDIO.
   * @return 训练课；不存在时返回 5001.
   */
  @Operation(summary = "训练课详情")
  @GetMapping("/routines/{type}")
  public Result<WorkoutRoutineVo> getRoutine(
      @Parameter(hidden = true) @CurrentUser Long userId, @PathVariable WorkoutType type) {
    return Result.success(workoutRoutineQueryService.getRoutine(userId, type));
  }
}
