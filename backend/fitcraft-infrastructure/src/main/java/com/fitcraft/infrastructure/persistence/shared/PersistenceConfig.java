package com.fitcraft.infrastructure.persistence.shared;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * 持久化装配：扫描本模块的 MyBatis-Flex Mapper.
 *
 * <p>Mapper 只允许放在 {@code infrastructure.persistence} 下，领域层与应用层只见仓储端口.
 *
 * @author wbh.
 * @since 2026/12/15 05:58:03.
 */
@Configuration(proxyBeanMethods = false)
@MapperScan(
    basePackages = "com.fitcraft.infrastructure.persistence",
    annotationClass = org.apache.ibatis.annotations.Mapper.class)
public class PersistenceConfig {}
