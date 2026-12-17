package com.fitcraft.application.plan;

/**
 * 备餐清单里一种食材的视图.
 *
 * @param foodCode 食材编码.
 * @param foodName 食材名称.
 * @param totalGrams 一周合计克重，单位 g.
 * @param times 一周出现的餐数.
 * @author wbh.
 * @since 2026/12/16 23:12:30.
 */
public record PrepItemVo(String foodCode, String foodName, int totalGrams, int times) {}
