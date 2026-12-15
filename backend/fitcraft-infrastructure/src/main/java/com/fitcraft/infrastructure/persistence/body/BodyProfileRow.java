package com.fitcraft.infrastructure.persistence.body;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.Gender;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * body_profile 表映射；created_at/updated_at 由数据库默认值维护，不在此映射.
 *
 * @author wbh.
 * @since 2026/12/15 06:04:44.
 */
@Getter
@Setter
@Table("body_profile")
public class BodyProfileRow {

  /** 自增主键. */
  @Id(keyType = KeyType.Auto)
  private Long id;

  /** 用户 id，唯一键. */
  private Long userId;

  /** 生理性别. */
  private Gender gender;

  /** 出生年份. */
  private Integer birthYear;

  /** 身高，单位 cm. */
  private BigDecimal heightCm;

  /** 当前体重，单位 kg. */
  private BigDecimal weightKg;

  /** 体脂率，单位 %. */
  private BigDecimal bodyFatPct;

  /** 腰围，单位 cm. */
  private BigDecimal waistCm;

  /** 臀围，单位 cm. */
  private BigDecimal hipCm;

  /** 建档体重，单位 kg. */
  private BigDecimal startWeightKg;

  /** 目标体重，单位 kg. */
  private BigDecimal targetWeightKg;

  /** 日常活动水平. */
  private ActivityLevel activityLevel;

  /** 伤病部位，逗号分隔的 Injury 枚举名，如 KNEE,LUMBAR. */
  private String injuries;
}
