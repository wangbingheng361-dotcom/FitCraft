package com.fitcraft.domain.plan;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 当日身体状态；疲惫与生理期会收窄当日热量缺口，并把当日训练换成拉伸恢复.
 *
 * @author wbh.
 * @since 2026/12/16 21:55:30.
 */
@Getter
@AllArgsConstructor
public enum Readiness {
  /** 标准. */
  NORMAL("标准", null, null),
  /** 状态充沛：按计划执行. */
  ENERGETIC("充沛", null, null),
  /** 疲惫：缺口不超过 150 kcal. */
  TIRED("疲惫降档", 150, "疲惫恢复模式：已适度放宽碳水预算，避免高强度训练。"),
  /** 生理期：缺口不超过 100 kcal. */
  PERIOD("生理期护养", 100, "生理期模式：已回调热量缺口，训练建议改为温和拉伸。");

  /** 页面展示名称. */
  private final String label;

  /** 当日热量缺口上限，单位 kcal；无需调整时为 null. */
  private final Integer maxDeficitKcal;

  /** 调整说明；无需调整时为 null. */
  private final String note;

  /**
   * 判断当日是否需要恢复：收窄缺口并以拉伸替代训练.
   *
   * @return 疲惫或生理期返回 true.
   */
  public boolean needsRecovery() {
    return maxDeficitKcal != null;
  }
}
