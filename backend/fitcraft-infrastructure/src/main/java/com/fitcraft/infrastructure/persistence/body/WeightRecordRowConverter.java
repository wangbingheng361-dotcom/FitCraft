package com.fitcraft.infrastructure.persistence.body;

import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.WeightRecord;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 体重记录 Row 与领域模型之间的转换.
 *
 * @author wbh.
 * @since 2026/12/17 17:40:42.
 */
@Mapper
public interface WeightRecordRowConverter {

  /**
   * 领域模型转 Row.
   *
   * @param record 体重记录.
   * @return 表映射对象.
   */
  @Mapping(target = "recordDate", source = "date")
  @Mapping(target = "weightKg", source = "measurement.weightKg")
  @Mapping(target = "bodyFatPct", source = "measurement.bodyFatPct")
  @Mapping(target = "waistCm", source = "measurement.waistCm")
  WeightRecordRow toRow(WeightRecord record);

  /**
   * Row 重建领域模型.
   *
   * @param row 表映射对象.
   * @return 体重记录.
   */
  @Mapping(target = "date", source = "recordDate")
  @Mapping(target = "measurement", source = ".")
  WeightRecord toDomain(WeightRecordRow row);

  /**
   * 由列值构造测量值；表里不存臀围.
   *
   * @param row 表映射对象.
   * @return 身体测量.
   */
  default BodyMeasurement toMeasurement(WeightRecordRow row) {
    return new BodyMeasurement(row.getWeightKg(), row.getBodyFatPct(), row.getWaistCm(), null);
  }
}
