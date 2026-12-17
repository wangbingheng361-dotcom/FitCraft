package com.fitcraft.domain.body;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link Injury#trainingNotice} 伤病安全提示测试.
 *
 * @author wbh.
 * @since 2026/12/17 01:14:50.
 */
class InjuryTest {

  /** 没有勾选伤病时不提示. */
  @Test
  void trainingNotice_noInjury_returnsNull() {
    assertThat(Injury.trainingNotice(Set.of())).isNull();
  }

  /** 同时勾选两种伤病：按声明顺序列出调整，并说明系统局限、建议就医或找专业教练、康复师. */
  @Test
  void trainingNotice_bothInjuries_listsAdjustmentsAndLimitation() {
    String notice = Injury.trainingNotice(Set.of(Injury.LUMBAR, Injury.KNEE));

    assertThat(notice)
        .startsWith("已按通用健身安全做法调整训练（膝盖不适：")
        .contains("；腰椎敏感：", "不能代替专业评估", "线下就医", "专业教练、康复师");
  }
}
