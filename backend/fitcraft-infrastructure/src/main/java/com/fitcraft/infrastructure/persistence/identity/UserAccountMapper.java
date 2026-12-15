package com.fitcraft.infrastructure.persistence.identity;

import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * user_account 表的 MyBatis-Flex Mapper.
 *
 * @author wbh.
 * @since 2026/12/15 05:58:03.
 */
@Mapper
public interface UserAccountMapper extends BaseMapper<UserAccountRow> {}
