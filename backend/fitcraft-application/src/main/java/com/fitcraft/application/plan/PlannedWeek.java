package com.fitcraft.application.plan;

import com.fitcraft.domain.body.BodySnapshot;
import com.fitcraft.domain.plan.PlanSettings;
import com.fitcraft.domain.plan.WeekMenu;
import java.util.Objects;

/**
 * 按执行中方案生成的一周推荐餐单及其依据，供周餐单与饮食记录用例共用.
 *
 * @param body 身体档案快照.
 * @param settings 执行中方案的参数.
 * @param menu 方案推荐的一周餐单（未合并用户的调整）.
 * @author wbh.
 * @since 2026/12/17 03:35:00.
 */
public record PlannedWeek(BodySnapshot body, PlanSettings settings, WeekMenu menu) {

  /** 校验各项必填. */
  public PlannedWeek {
    Objects.requireNonNull(body, "body");
    Objects.requireNonNull(settings, "settings");
    Objects.requireNonNull(menu, "menu");
  }
}
