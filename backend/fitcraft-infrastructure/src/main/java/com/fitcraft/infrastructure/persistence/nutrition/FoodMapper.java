package com.fitcraft.infrastructure.persistence.nutrition;

import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * food 表的 MyBatis-Flex Mapper.
 *
 * @author wbh.
 * @since 2026/12/15 06:09:12.
 */
@Mapper
public interface FoodMapper extends BaseMapper<FoodRow> {}
