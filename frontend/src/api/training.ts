import { request } from './http'
import type { WorkoutRoutineVo, WorkoutType } from './types'

/** 训练相关的业务结果码，与后端 TrainingErrorCode 保持一致. */
export const TrainingErrorCode = {
  ROUTINE_NOT_FOUND: 5001,
} as const

export function listWorkoutRoutines(): Promise<WorkoutRoutineVo[]> {
  return request<WorkoutRoutineVo[]>({ url: '/api/v1/training/routines' })
}

export function getWorkoutRoutine(type: WorkoutType): Promise<WorkoutRoutineVo> {
  return request<WorkoutRoutineVo>({ url: `/api/v1/training/routines/${type}` })
}
