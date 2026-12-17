package com.fitcraft.application.nutrition;

import com.fitcraft.domain.nutrition.DietAlertLevel;
import java.time.DayOfWeek;
import java.time.LocalDate;

/**
 * 饮食周历上的一天：日期、评分与状态灯.
 *
 * @param date 日期.
 * @param dayOfWeek 星期几.
 * @param today 是否为今天.
 * @param customized 是否调整过；未调整时沿用方案推荐餐单.
 * @param targetKcal 当日目标热量，单位 kcal.
 * @param energyKcal 当日餐单热量，单位 kcal.
 * @param score 饮食评分 0~100；没有添加食材时为 0.
 * @param grade 等级符号：S/A/B/C/D，没有添加食材时为“-”.
 * @param status 状态灯.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record DietDaySummaryVo(
    LocalDate date,
    DayOfWeek dayOfWeek,
    boolean today,
    boolean customized,
    int targetKcal,
    int energyKcal,
    int score,
    String grade,
    DietAlertLevel status) {}
