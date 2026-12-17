package com.fitcraft.application.nutrition;

/**
 * 外食点单红绿灯指南.
 *
 * @param scene 外食场景.
 * @param recommended 优选（绿灯）.
 * @param moderate 控量（黄灯）.
 * @param avoid 避坑（红灯）.
 * @author wbh.
 * @since 2026/12/17 03:40:00.
 */
public record EatingOutGuideVo(String scene, String recommended, String moderate, String avoid) {}
