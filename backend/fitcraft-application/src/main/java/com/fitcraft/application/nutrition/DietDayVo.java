package com.fitcraft.application.nutrition;

import com.fitcraft.application.plan.DayTargetsVo;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/**
 * 某一天的饮食记录：目标、四餐与评分.
 *
 * @param date 日期.
 * @param dayOfWeek 星期几.
 * @param today 是否为今天.
 * @param customized 是否调整过；未调整时为方案推荐餐单.
 * @param targets 当日练与吃目标；今天按当天打卡的身体状态与训练完成情况计算.
 * @param meals 四餐，按餐次顺序排列.
 * @param evaluation 评分与把关结果.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record DietDayVo(
    LocalDate date,
    DayOfWeek dayOfWeek,
    boolean today,
    boolean customized,
    DayTargetsVo targets,
    List<DietMealVo> meals,
    DietEvaluationVo evaluation) {}
