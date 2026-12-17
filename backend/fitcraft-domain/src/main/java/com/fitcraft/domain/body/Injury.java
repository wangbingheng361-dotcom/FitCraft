package com.fitcraft.domain.body;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 伤病与敏感部位：训练按通用健身安全做法替换高冲击训练和相关动作，并提示系统的局限.
 *
 * <p>替换只是通用做法，系统无法评估具体伤情，所以每次替换都要附上就医或寻求专业指导的建议，见 {@link #trainingNotice(Set)}.
 *
 * @author wbh.
 * @since 2026/12/15 05:02:10.
 */
@Getter
@AllArgsConstructor
public enum Injury {
  /** 膝盖不适：避开跳跃、深屈膝和冲击类动作. */
  KNEE("膝盖不适", "高冲击训练改为护膝有氧，深蹲、分腿蹲、慢跑和鸽子式改为对膝关节压力更小的动作"),
  /** 腰椎敏感：避开脊柱负重前屈、反复卷腹和腰部后伸. */
  LUMBAR("腰椎敏感", "高冲击训练改为护膝有氧，俯身划船、硬拉、卷腹、腰部后伸和慢跑改为保持脊柱中立的动作");

  /** 系统局限与就医建议，任何伤病替换都要附上. */
  private static final String LIMITATION_NOTE =
      "系统无法了解你的具体伤情，这些调整不能代替专业评估。训练中如出现疼痛或不适请立即停止，建议先线下就医，" + "或在专业教练、康复师指导下训练。";

  /** 页面展示名称. */
  private final String label;

  /** 系统据此对训练做的通用安全调整. */
  private final String trainingAdjustment;

  /**
   * 生成伤病对应的训练安全提示：列出各伤病的调整，并说明系统局限、建议线下就医或寻求专业指导.
   *
   * @param injuries 用户勾选的伤病.
   * @return 安全提示；没有伤病时为 null.
   */
  public static String trainingNotice(Set<Injury> injuries) {
    if (injuries.isEmpty()) {
      return null;
    }
    String adjustments =
        Arrays.stream(values())
            .filter(injuries::contains)
            .map(injury -> injury.label + "：" + injury.trainingAdjustment)
            .collect(Collectors.joining("；"));
    return "已按通用健身安全做法调整训练（" + adjustments + "）。" + LIMITATION_NOTE;
  }
}
