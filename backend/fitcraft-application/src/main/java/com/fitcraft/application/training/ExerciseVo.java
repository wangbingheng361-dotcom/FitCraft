package com.fitcraft.application.training;

/**
 * 训练课里一个动作的视图；因伤病替换过的动作附带原动作名称与替换原因.
 *
 * @param name 动作名称.
 * @param sets 组数.
 * @param reps 每组次数或时长（展示文本）.
 * @param restSeconds 组间休息，单位秒，0 表示不休息.
 * @param muscle 目标肌群或用途.
 * @param replacedName 被替换的原动作名称；未替换时为 null.
 * @param replacedForLabel 替换原因，即伤病名称，如“腰椎敏感”；未替换时为 null.
 * @author wbh.
 * @since 2026/12/17 00:30:20.
 */
public record ExerciseVo(
    String name,
    int sets,
    String reps,
    int restSeconds,
    String muscle,
    String replacedName,
    String replacedForLabel) {}
