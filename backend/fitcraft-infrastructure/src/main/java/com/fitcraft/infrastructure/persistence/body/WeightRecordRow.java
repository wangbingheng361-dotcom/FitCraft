package com.fitcraft.infrastructure.persistence.body;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * 表 weight_record 的映射对象，只在基础设施层使用.
 *
 * @author wbh.
 * @since 2026/12/17 17:40:42.
 */
@Getter
@Setter
@Table("weight_record")
public class WeightRecordRow {

  /** 主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 用户 id. */
  private Long userId;

  /** 记录日期. */
  private LocalDate recordDate;

  /** 体重 kg. */
  private BigDecimal weightKg;

  /** 体脂率 %，可空. */
  private BigDecimal bodyFatPct;

  /** 腰围 cm，可空. */
  private BigDecimal waistCm;
}
