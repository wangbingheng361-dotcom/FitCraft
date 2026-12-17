package com.fitcraft.application.nutrition;

import java.time.LocalDate;
import java.util.List;

/**
 * 本周（周一到周日）的饮食周历.
 *
 * @param today 今天的日期（业务时区）.
 * @param days 周一到周日 7 天.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record DietWeekVo(LocalDate today, List<DietDaySummaryVo> days) {}
