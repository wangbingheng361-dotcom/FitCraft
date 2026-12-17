package com.fitcraft.domain.nutrition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitcraft.domain.shared.BusinessException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * 饮食记录周范围测试.
 *
 * @author wbh.
 * @since 2026/12/17 02:52:00.
 */
class DietWeekTest {

  /** 周四所在的一周从周一 12/14 到周日 12/20. */
  @Test
  void containing_thursday_spansMondayToSunday() {
    DietWeek week = DietWeek.containing(LocalDate.of(2026, 12, 17));

    assertThat(week.dates())
        .hasSize(7)
        .startsWith(LocalDate.of(2026, 12, 14))
        .endsWith(LocalDate.of(2026, 12, 20));
  }

  /** 调整下周的餐单时拒绝并说明本周的日期范围. */
  @Test
  void checkContains_nextWeek_throwsDateOutOfWeek() {
    DietWeek week = DietWeek.containing(LocalDate.of(2026, 12, 17));

    assertThatThrownBy(() -> week.checkContains(LocalDate.of(2026, 12, 21)))
        .isInstanceOf(BusinessException.class)
        .hasMessage("只能调整本周（2026-12-14 ~ 2026-12-20）的餐单，当前为 2026-12-21")
        .extracting(error -> ((BusinessException) error).getErrorCode())
        .isEqualTo(NutritionErrorCode.DATE_OUT_OF_WEEK);
  }
}
