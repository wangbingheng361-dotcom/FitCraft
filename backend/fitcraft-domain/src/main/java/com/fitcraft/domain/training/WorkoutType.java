package com.fitcraft.domain.training;

import com.fitcraft.domain.body.BodySnapshot;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 训练类型：方案每周排期里每天对应一种类型，时长与消耗取自原型 {@code data.js#WORKOUT_LIBRARY}.
 *
 * <p>方案规则会按具体类型分支（HIIT 拦截、上下肢连练、休息日判断），因此用枚举建模；各类型的动作明细是可运营的参考数据， 由 {@link WorkoutRoutine}
 * 从迁移导入的动作库加载.
 *
 * @author wbh.
 * @since 2026/12/16 21:52:10.
 */
@Getter
@AllArgsConstructor
public enum WorkoutType {
  /** 上肢力量. */
  UPPER("上肢力量", "上肢", 38, 245, false, "胸背肩臂塑形 · 提升静态代谢"),
  /** 下肢臀腿. */
  LOWER("下肢臀腿", "下肢", 42, 290, false, "大肌群燃脂 · 紧致臀腿线条"),
  /** 核心紧致. */
  CORE("核心紧致", "核心", 30, 195, false, "深层腹横肌激活 · 收紧腰围"),
  /** 中速有氧. */
  CARDIO("中速有氧", "有氧", 35, 270, false, "Zone 2 黄金燃脂心率 (125~145 bpm)"),
  /** 护膝有氧：全程零跳跃，替代 HIIT 的关节友好选项. */
  LOW_CARDIO("护膝有氧", "护膝", 35, 235, false, "全程零跳跃 · 关节友好燃脂"),
  /** HIIT 燃脂：含跳跃，膝盖不适或大基数时禁止. */
  HIIT("HIIT燃脂", "HIIT", 25, 305, true, "短时高强度间歇 · 提升后燃效应"),
  /** 拉伸恢复：计作休息日，疲惫或生理期时替代当日训练. */
  STRETCH("拉伸恢复", "拉伸", 20, 75, false, "改善体态与酸痛 · 促进肌肉修复"),
  /** 完全休息. */
  REST("完全休息", "休息", 0, 0, false, "肌肉修复与皮质醇回落 · 保持日常步数即可");

  /** 页面展示名称. */
  private final String label;

  /** 排期格子里的短名称. */
  private final String shortLabel;

  /** 建议时长，单位分钟. */
  private final int durationMinutes;

  /** 完成一次的估算消耗，单位 kcal. */
  private final int energyKcal;

  /** 是否含跳跃等高冲击动作. */
  private final boolean highImpact;

  /** 训练重点说明. */
  private final String focus;

  /**
   * 判断是否计为训练日；拉伸与完全休息都计为休息日，影响当日热量缺口与碳水占比.
   *
   * @return 训练日返回 true.
   */
  public boolean isTrainingDay() {
    return this != REST && this != STRETCH;
  }

  /**
   * 判断是否为需要 48 小时恢复的大肌群分化训练（上肢或下肢）.
   *
   * @return 上肢或下肢力量返回 true.
   */
  public boolean isMajorMuscleSplit() {
    return this == UPPER || this == LOWER;
  }

  /**
   * 按身体状况换成安全的训练类型：膝关节需要保护或腰椎敏感时，高冲击训练改为护膝有氧，其余类型不变.
   *
   * @param body 身体状况.
   * @return 适合该用户的训练类型.
   */
  public WorkoutType adaptedFor(BodySnapshot body) {
    return highImpact && body.avoidsHighImpact() ? LOW_CARDIO : this;
  }
}
