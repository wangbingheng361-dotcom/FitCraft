package com.fitcraft.infrastructure.persistence.nutrition;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * diet_day 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/17 03:20:00.
 */
@Getter
@Setter
@Table("diet_day")
public class DietDayRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 用户 id. */
  private Long userId;

  /** 日期（业务时区）. */
  private LocalDate dietDate;
}
