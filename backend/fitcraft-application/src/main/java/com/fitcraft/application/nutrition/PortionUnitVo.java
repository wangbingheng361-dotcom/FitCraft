package com.fitcraft.application.nutrition;

import java.math.BigDecimal;

/**
 * 食材的份量单位视图：按份量记录时的刻度范围与换算参考.
 *
 * @param name 单位名称，如 拳、个、碗.
 * @param grams 每个单位约合的克重，单位 g.
 * @param minUnits 可选的最少份数，精度 0.5.
 * @param maxUnits 可选的最多份数，精度 0.5.
 * @author wbh.
 * @since 2026/12/18 00:51:41.
 */
public record PortionUnitVo(
    String name, BigDecimal grams, BigDecimal minUnits, BigDecimal maxUnits) {}
