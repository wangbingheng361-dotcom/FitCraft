package com.fitcraft.application.nutrition;

import java.util.List;

/**
 * 大餐后的 48 小时温和对冲建议.
 *
 * @param excessKcal 计入的超出热量，单位 kcal（150~2000）.
 * @param fatEquivGrams 理论上折合的脂肪，单位 g.
 * @param perDayTrimKcal 未来两天每天少吃的热量，单位 kcal.
 * @param walkMinutes 未来两天每天餐后快走的分钟数.
 * @param reassurance 安抚说明.
 * @param steps 对冲步骤.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record CheatMealRescueVo(
    int excessKcal,
    int fatEquivGrams,
    int perDayTrimKcal,
    int walkMinutes,
    String reassurance,
    List<String> steps) {}
