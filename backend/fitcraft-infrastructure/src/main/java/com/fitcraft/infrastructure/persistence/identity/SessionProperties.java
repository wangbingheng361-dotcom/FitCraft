package com.fitcraft.infrastructure.persistence.identity;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 会话配置，前缀 {@code fitcraft.session}.
 *
 * @param ttl 令牌有效期，默认 7 天；到期后小程序静默重新登录.
 * @author wbh.
 * @since 2026/12/15 06:13:27.
 */
@ConfigurationProperties(prefix = "fitcraft.session")
public record SessionProperties(@DefaultValue("7d") Duration ttl) {}
