package com.fitcraft.infrastructure.persistence.body;

import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.Injury;
import com.fitcraft.infrastructure.persistence.shared.DelimitedColumns;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 身体档案 领域模型 ↔ Row 转换：值对象拍平为列，伤病集合编码为逗号分隔列.
 *
 * @author wbh.
 * @since 2026/12/15 06:04:44.
 */
@Mapper
public interface BodyProfileRowConverter {

  /**
   * 领域模型转 Row.
   *
   * @param profile 身体档案.
   * @return 表映射对象.
   */
  @Mapping(target = "gender", source = "personalInfo.gender")
  @Mapping(target = "birthYear", source = "personalInfo.birthYear")
  @Mapping(target = "heightCm", source = "personalInfo.heightCm")
  @Mapping(target = "weightKg", source = "measurement.weightKg")
  @Mapping(target = "bodyFatPct", source = "measurement.bodyFatPct")
  @Mapping(target = "waistCm", source = "measurement.waistCm")
  @Mapping(target = "hipCm", source = "measurement.hipCm")
  @Mapping(target = "activityLevel", source = "condition.activityLevel")
  @Mapping(target = "injuries", source = "condition.injuries")
  BodyProfileRow toRow(BodyProfile profile);

  /**
   * Row 重建领域模型.
   *
   * @param row 表映射对象.
   * @return 身体档案.
   */
  @Mapping(target = "personalInfo", source = ".")
  @Mapping(target = "measurement", source = ".")
  @Mapping(target = "condition", source = ".")
  BodyProfile toDomain(BodyProfileRow row);

  /**
   * 伤病集合编码为列值.
   *
   * @param injuries 伤病集合.
   * @return 逗号分隔的枚举名.
   */
  default String toInjuryColumn(Set<Injury> injuries) {
    return DelimitedColumns.join(injuries);
  }

  /**
   * 列值解码为伤病集合.
   *
   * @param column 逗号分隔的枚举名.
   * @return 伤病集合.
   */
  default Set<Injury> toInjurySet(String column) {
    return DelimitedColumns.splitToEnumSet(column, Injury.class);
  }
}
