package com.fitcraft.infrastructure.persistence.identity;

import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * user_session 表的 MyBatis-Flex Mapper.
 *
 * @author wbh.
 * @since 2026/12/18 00:47:31.
 */
@Mapper
public interface UserSessionMapper extends BaseMapper<UserSessionRow> {}
