package com.fitcraft.infrastructure.wechat;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 微信小程序配置，前缀 {@code fitcraft.wechat}；AppSecret 只能经环境变量注入，不得写入仓库.
 *
 * @param appId 小程序 AppID.
 * @param appSecret 小程序 AppSecret.
 * @param baseUrl 微信接口地址，测试时可指向桩服务.
 * @param timeout 调用微信接口的连接与读取超时.
 * @param stubEnabled 是否启用本地桩实现（只允许 dev 环境开启）.
 * @author wbh.
 * @since 2026/12/15 06:13:27.
 */
@ConfigurationProperties(prefix = "fitcraft.wechat")
public record WeChatProperties(
    String appId,
    String appSecret,
    @DefaultValue("https://api.weixin.qq.com") String baseUrl,
    @DefaultValue("3s") Duration timeout,
    @DefaultValue("false") boolean stubEnabled) {}
