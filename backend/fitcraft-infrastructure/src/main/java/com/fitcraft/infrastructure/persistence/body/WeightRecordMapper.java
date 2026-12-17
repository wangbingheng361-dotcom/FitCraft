package com.fitcraft.infrastructure.persistence.body;

import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 体重记录表的 MyBatis-Flex Mapper.
 *
 * @author wbh.
 * @since 2026/12/17 17:40:42.
 */
@Mapper
public interface WeightRecordMapper extends BaseMapper<WeightRecordRow> {}
