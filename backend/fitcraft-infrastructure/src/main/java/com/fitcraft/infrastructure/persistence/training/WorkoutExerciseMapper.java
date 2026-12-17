package com.fitcraft.infrastructure.persistence.training;

import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * workout_exercise 表的 MyBatis-Flex Mapper.
 *
 * @author wbh.
 * @since 2026/12/17 00:24:10.
 */
@Mapper
public interface WorkoutExerciseMapper extends BaseMapper<WorkoutExerciseRow> {}
