package com.fitcraft.domain.nutrition;

import java.util.Objects;

/**
 * 外食点单红绿灯指南，来自原型 {@code data.js#EATING_OUT_GUIDE}，参考数据由迁移写入.
 *
 * @param scene 场景，如“麻辣烫 / 冒菜”.
 * @param recommended 优选（绿灯）.
 * @param moderate 控量（黄灯）.
 * @param avoid 避坑（红灯）.
 * @author wbh.
 * @since 2026/12/17 02:30:00.
 */
public record EatingOutGuide(String scene, String recommended, String moderate, String avoid) {

  /** 校验各项必填. */
  public EatingOutGuide {
    Objects.requireNonNull(scene, "scene");
    Objects.requireNonNull(recommended, "recommended");
    Objects.requireNonNull(moderate, "moderate");
    Objects.requireNonNull(avoid, "avoid");
  }
}
