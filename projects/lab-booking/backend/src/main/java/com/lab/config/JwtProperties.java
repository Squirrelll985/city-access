package com.lab.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置项：对应 application.yml 中的 jwt.*
 */
@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /** 签名密钥（HS256 要求不少于 32 字节） */
    private String secret;

    /** 令牌有效期（天） */
    private Integer expireDays = 7;
}
