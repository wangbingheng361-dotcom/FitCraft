package com.fitcraft.domain.plan;

import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * 内置方案：运营维护的「练 + 吃」完整周期方案，用户侧只读，启用时复制为用户自己的方案.
 *
 * <p>数据来自迁移脚本，下架版本保留原分周说明；{@code builder()} 只供仓储重建.
 *
 * @author wbh.
 * @since 2026/12/16 21:59:40.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class PlanTemplate {

  /** 主键. */
  private final Long id;

  /** 方案业务编码，如 plan_gentle_cut. */
  private final String code;

  /** 方案名称. */
  private final String name;

  /** 课程特色，不代表个性化推荐. */
  private final String tag;

  /** 适合人群说明. */
  private final String suitableFor;

  /** 方案简介. */
  private final String summary;

  /** 训练前需要准备的器材与场地. */
  private final String equipment;

  /** 结合执行场景的日常饮食建议. */
  private final String nutritionTip;

  /** 训练强度. */
  private final Intensity intensity;

  /** 周期周数. */
  private final int durationWeeks;

  /** 练与吃参数. */
  private final PlanSettings settings;

  /** 分周阶段，按周次排列. */
  private final List<PlanPhase> phases;
}
