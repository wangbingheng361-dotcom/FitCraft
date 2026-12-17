package com.fitcraft.application.body;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 记录体重的入参：同一天再次记录时整体覆盖；取值范围与可记录的日期由领域层校验.
 *
 * @author wbh.
 * @since 2026/12/17 17:44:16.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordWeightCmd {

  /** 记录日期，不填为今天；可补记今天及之前 60 天. */
  private LocalDate date;

  /** 体重，单位 kg. */
  @NotNull(message = "体重不能为空")
  private BigDecimal weightKg;

  /** 体脂率，单位 %，可不填. */
  private BigDecimal bodyFatPct;

  /** 腰围，单位 cm，可不填. */
  private BigDecimal waistCm;
}
