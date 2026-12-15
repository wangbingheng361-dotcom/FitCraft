package com.fitcraft.application.body;

import com.fitcraft.domain.body.ActivityLevel;
import com.fitcraft.domain.body.Gender;
import com.fitcraft.domain.body.Injury;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 新建或修改身体档案的入参；只校验必填，取值范围由领域值对象统一校验.
 *
 * @author wbh.
 * @since 2026/12/15 05:38:52.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveBodyProfileCmd {

  /** 生理性别. */
  @NotNull(message = "性别不能为空")
  private Gender gender;

  /** 出生年份，如 1999. */
  @NotNull(message = "出生年份不能为空")
  private Integer birthYear;

  /** 身高，单位 cm. */
  @NotNull(message = "身高不能为空")
  private BigDecimal heightCm;

  /** 当前体重，单位 kg. */
  @NotNull(message = "体重不能为空")
  private BigDecimal weightKg;

  /** 体脂率，单位 %，可不填. */
  private BigDecimal bodyFatPct;

  /** 腰围，单位 cm，可不填. */
  private BigDecimal waistCm;

  /** 臀围，单位 cm，可不填. */
  private BigDecimal hipCm;

  /** 目标体重，单位 kg. */
  @NotNull(message = "目标体重不能为空")
  private BigDecimal targetWeightKg;

  /** 日常活动水平. */
  @NotNull(message = "活动水平不能为空")
  private ActivityLevel activityLevel;

  /** 伤病与敏感部位，无伤病时传空数组或不传. */
  private Set<Injury> injuries;
}
