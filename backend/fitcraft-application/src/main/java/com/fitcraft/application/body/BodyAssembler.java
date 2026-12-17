package com.fitcraft.application.body;

import com.fitcraft.domain.body.BodyMeasurement;
import com.fitcraft.domain.body.BodyMetrics;
import com.fitcraft.domain.body.BodyProfile;
import com.fitcraft.domain.body.FitnessCondition;
import com.fitcraft.domain.body.Injury;
import com.fitcraft.domain.body.WeightRecord;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 身体档案的对象转换：Cmd → 领域值对象，领域模型 → Vo.
 *
 * <p>个人信息需要按当前年份校验年龄，由应用服务调用 {@code PersonalInfo.of} 构造，不在这里映射.
 *
 * @author wbh.
 * @since 2026/12/15 05:38:52.
 */
@Mapper(imports = Injury.class)
public interface BodyAssembler {

  /**
   * 从入参提取本次身体测量.
   *
   * @param cmd 保存档案入参.
   * @return 身体测量值对象.
   */
  BodyMeasurement toMeasurement(SaveBodyProfileCmd cmd);

  /**
   * 从记录体重的入参提取测量值.
   *
   * @param cmd 记录体重入参.
   * @return 身体测量值对象.
   */
  @Mapping(target = "hipCm", ignore = true) // 体重记录只记体重、体脂率、腰围
  BodyMeasurement toMeasurement(RecordWeightCmd cmd);

  /**
   * 体重记录转视图.
   *
   * @param record 体重记录.
   * @return 记录视图.
   */
  @Mapping(target = "weightKg", source = "measurement.weightKg")
  @Mapping(target = "bodyFatPct", source = "measurement.bodyFatPct")
  @Mapping(target = "waistCm", source = "measurement.waistCm")
  WeightRecordVo toVo(WeightRecord record);

  /**
   * 体重记录列表转视图.
   *
   * @param records 体重记录.
   * @return 记录视图，顺序不变.
   */
  List<WeightRecordVo> toRecordVos(List<WeightRecord> records);

  /**
   * 从入参提取活动水平与伤病.
   *
   * @param cmd 保存档案入参.
   * @return 身体条件值对象.
   */
  FitnessCondition toCondition(SaveBodyProfileCmd cmd);

  /**
   * 档案转视图.
   *
   * @param profile 身体档案.
   * @return 档案视图.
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
  @Mapping(
      target = "injuryNotice",
      expression = "java(Injury.trainingNotice(profile.getCondition().injuries()))")
  BodyProfileVo toVo(BodyProfile profile);

  /**
   * 代谢指标转视图.
   *
   * @param metrics 代谢指标.
   * @return 指标视图.
   */
  @Mapping(target = "bmiLevelLabel", source = "bmiLevel.label")
  @Mapping(target = "idealWeightMinKg", source = "idealWeightRange.min")
  @Mapping(target = "idealWeightMaxKg", source = "idealWeightRange.max")
  BodyMetricsVo toVo(BodyMetrics metrics);
}
